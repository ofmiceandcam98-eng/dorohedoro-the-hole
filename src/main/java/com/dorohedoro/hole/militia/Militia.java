package com.dorohedoro.hole.militia;

import com.dorohedoro.hole.entity.MilitiaMemberEntity;
import com.dorohedoro.hole.faction.FactionStanding;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * The Hole Militia's world state, patrols, restoration orders, recruitment and commands. {@code /dorohedoro militia}
 * shows the state; subcommands set the stage, the three measures and whether patrols spawn, {@code patrol} calls one
 * near you now, {@code orders} reads out the current orders and {@code record <n>} hands you one of the records.
 */
public final class Militia {
    private Militia() {}

    public static void register() {
        MilitiaSpawner.register();
        NeoForge.EVENT_BUS.addListener(Militia::death);
        NeoForge.EVENT_BUS.addListener(MilitiaOrders::death);
        NeoForge.EVENT_BUS.addListener(Militia::recruitInteract);
    }

    // ------------------------------------------------------------------------------------------------- recruitment

    /**
     * Recruitment [AU]: sneak and use a Militia Spear on a resident with no trade (an unemployed villager or a nitwit),
     * and they take it up and join the militia as a volunteer who keeps watch where they lived. The militia must know
     * the player ({@link MilitiaOrders#RECRUIT_STANDING} standing). Each recruit counts towards the recruitment orders.
     */
    private static void recruitInteract(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof net.minecraft.world.entity.npc.Villager villager)) return;
        if (!event.getEntity().isShiftKeyDown() || !(event.getItemStack().getItem() instanceof com.dorohedoro.hole.item.MilitiaSpearItem)) return;
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        if (event.getEntity() instanceof ServerPlayer player) recruit(player, villager, event.getItemStack());
    }

    /** Turns a resident into a volunteer, if they and the militia are willing. Returns the recruit, or null. */
    public static MilitiaMemberEntity recruit(ServerPlayer player, net.minecraft.world.entity.npc.Villager villager, net.minecraft.world.item.ItemStack spear) {
        var profession = villager.getVillagerData().getProfession();
        String refusal = villager.isBaby() ? "young"
                : profession != net.minecraft.world.entity.npc.VillagerProfession.NONE && profession != net.minecraft.world.entity.npc.VillagerProfession.NITWIT ? "employed"
                : FactionStanding.of(player).militia() < MilitiaOrders.RECRUIT_STANDING ? "unknown" : null;
        if (refusal != null) {
            player.displayClientMessage(Component.translatable("militia.dorohedoro.recruit." + refusal), true);
            return null;
        }
        ServerLevel level = player.serverLevel();
        MilitiaMemberEntity m = com.dorohedoro.hole.registry.ModEntities.MILITIA.get().create(level);
        if (m == null) return null;
        m.moveTo(villager.getX(), villager.getY(), villager.getZ(), villager.getYRot(), villager.getXRot());
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(villager.blockPosition()), net.minecraft.world.entity.MobSpawnType.CONVERSION, null);
        m.setRank(MilitiaMemberEntity.Rank.VOLUNTEER);
        m.setHome(villager.blockPosition());
        m.setPersistenceRequired();
        if (villager.hasCustomName()) m.setCustomName(villager.getCustomName());
        // Free the bed and meeting point they held, as a villager who dies does.
        for (var memory : java.util.List.of(net.minecraft.world.entity.ai.memory.MemoryModuleType.HOME,
                net.minecraft.world.entity.ai.memory.MemoryModuleType.JOB_SITE, net.minecraft.world.entity.ai.memory.MemoryModuleType.POTENTIAL_JOB_SITE,
                net.minecraft.world.entity.ai.memory.MemoryModuleType.MEETING_POINT)) villager.releasePoi(memory);
        villager.discard();
        level.addFreshEntity(m);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, m.getX(), m.getY() + 1.2, m.getZ(), 10, 0.4, 0.5, 0.4, 0.0);
        level.playSound(null, m.blockPosition(), net.minecraft.sounds.SoundEvents.VILLAGER_YES, net.minecraft.sounds.SoundSource.NEUTRAL, 1.0F, 1.0F);
        if (!player.getAbilities().instabuild) spear.shrink(1);
        player.sendSystemMessage(Component.translatable("militia.dorohedoro.recruit.joined").withStyle(net.minecraft.ChatFormatting.GOLD));
        com.dorohedoro.hole.progress.HoleAdvancements.award(player, com.dorohedoro.hole.progress.HoleAdvancements.MILITIA_RECRUITED);
        MilitiaOrders.contribute(player, MilitiaOrders.Kind.RECRUITS, 1);
        return m;
    }

    /** A player who kills a militia member loses the militia's and the residents' trust; the Cross-Eyes approve. */
    private static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof MilitiaMemberEntity)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        FactionStanding.changeResidents(player, -10, "militia_killed");
        // The militia never forget a killing; the Cross-Eyes approve.
        FactionStanding.changeMilitia(player, -20, "killed");
        FactionStanding.changeCrossEyes(player, 4, "militia_killed");
        MilitiaState state = MilitiaState.get(player.server);
        state.setStrength(state.strength() - 1);
        state.setSupport(state.support() - 1);
        FactionStanding.syncAll(player.server);
    }

    /** {@code militia ...}, attached under {@code /dorohedoro}. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("militia")
                .executes(ctx -> show(ctx.getSource()))
                .then(Commands.literal("stage").then(Commands.argument("stage", IntegerArgumentType.integer(0, MilitiaState.MAX_STAGE))
                        .executes(ctx -> set(ctx.getSource(), MilitiaState::setStage, IntegerArgumentType.getInteger(ctx, "stage")))))
                .then(Commands.literal("support").then(Commands.argument("value", IntegerArgumentType.integer(0, 100))
                        .executes(ctx -> set(ctx.getSource(), MilitiaState::setSupport, IntegerArgumentType.getInteger(ctx, "value")))))
                .then(Commands.literal("strength").then(Commands.argument("value", IntegerArgumentType.integer(0, 100))
                        .executes(ctx -> set(ctx.getSource(), MilitiaState::setStrength, IntegerArgumentType.getInteger(ctx, "value")))))
                .then(Commands.literal("extremism").then(Commands.argument("value", IntegerArgumentType.integer(0, 100))
                        .executes(ctx -> set(ctx.getSource(), MilitiaState::setExtremism, IntegerArgumentType.getInteger(ctx, "value")))))
                .then(Commands.literal("spawning").then(Commands.argument("on", BoolArgumentType.bool())
                        .executes(ctx -> {
                            MilitiaState state = MilitiaState.get(ctx.getSource().getServer());
                            state.setSpawning(BoolArgumentType.getBool(ctx, "on"));
                            return show(ctx.getSource());
                        })))
                .then(Commands.literal("patrol").executes(ctx -> patrol(ctx.getSource())))
                .then(Commands.literal("orders").executes(ctx -> {
                    ctx.getSource().getPlayerOrException();
                    MilitiaOrders.tell(ctx.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("record").then(Commands.argument("n", IntegerArgumentType.integer(1, MilitiaRecords.COUNT))
                        .executes(ctx -> {
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            p.getInventory().add(MilitiaRecords.stack(IntegerArgumentType.getInteger(ctx, "n")));
                            return 1;
                        })));
    }

    private static int show(CommandSourceStack source) {
        FactionStanding.syncAll(source.getServer());
        String line = "Hole Militia: " + MilitiaState.get(source.getServer()).describe();
        source.sendSuccess(() -> Component.literal(line), false);
        return 1;
    }

    private static int set(CommandSourceStack source, BiConsumer<MilitiaState, Integer> setter, int value) {
        setter.accept(MilitiaState.get(source.getServer()), value);
        return show(source);
    }

    private static int patrol(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        BlockPos at = BlockPos.containing(source.getPosition());
        List<MilitiaMemberEntity> members = MilitiaSpawner.spawnPatrol(level, at, level.getRandom(), MilitiaState.get(source.getServer()));
        if (members.isEmpty()) {
            source.sendFailure(Component.literal("No Hole street 32 to 56 blocks from here for a patrol (patrols only walk the Hole's surface districts)."));
            return 0;
        }
        BlockPos where = members.get(0).blockPosition();
        StringBuilder ranks = new StringBuilder();
        for (MilitiaMemberEntity m : members) ranks.append(ranks.isEmpty() ? "" : ", ").append(m.rank().id);
        source.sendSuccess(() -> Component.literal("A patrol of " + members.size() + " (" + ranks + ") at "
                + where.getX() + " " + where.getY() + " " + where.getZ()), true);
        return members.size();
    }
}
