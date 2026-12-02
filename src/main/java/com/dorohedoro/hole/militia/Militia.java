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
 * The Hole Militia's world state, patrols and commands. {@code /dorohedoro militia} shows the state; subcommands set
 * the stage, the three measures and whether patrols spawn, and {@code patrol} calls one near you now.
 */
public final class Militia {
    private Militia() {}

    public static void register() {
        MilitiaSpawner.register();
        NeoForge.EVENT_BUS.addListener(Militia::death);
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
                .then(Commands.literal("patrol").executes(ctx -> patrol(ctx.getSource())));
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
