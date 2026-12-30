package com.dorohedoro.hole.devil;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.devil.DevilRecord.Stage;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.Arrays;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /devilexam}: where you stand, for any player. For operators, {@code /devilexam stage <player> <stage>} puts a
 * player at the start of a stage and {@code /devilexam days <player> <n>} sets how many of the ten days are behind them.
 */
@EventBusSubscriber(modid = Dorohedoro.MOD_ID)
public final class DevilCommand {
    private DevilCommand() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("devilexam")
                .executes(c -> {
                    DevilExam.status(c.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("stage").requires(s -> s.hasPermission(2)).then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("stage", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Stage.values()).map(Stage::id), b))
                                .executes(c -> stage(c.getSource(), EntityArgument.getPlayer(c, "player"), StringArgumentType.getString(c, "stage"))))))
                .then(Commands.literal("days").requires(s -> s.hasPermission(2)).then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("days", IntegerArgumentType.integer(0, 10))
                                .executes(c -> days(c.getSource(), EntityArgument.getPlayer(c, "player"), IntegerArgumentType.getInteger(c, "days")))))));
    }

    /** The record of a player who has just come to this stage the usual way. */
    static DevilRecord at(DevilRecord r, Stage stage) {
        DevilRecord clean = DevilRecord.NONE.begin(Stage.ARMOR);
        if (r.suitLent()) clean = clean.withSuitLent();
        if (stage == Stage.NONE) return r.suitLent() ? DevilRecord.NONE.withSuitLent() : DevilRecord.NONE;
        if (stage == Stage.ARMOR) return clean;
        clean = clean.withArmor(DevilRules.ARMOR_TICKS, DevilRules.MARCH_BLOCKS * 100);
        if (stage != Stage.BATS) clean = clean.withRounds(DevilRules.BAT_ROUNDS);
        if (stage != Stage.BATS && stage != Stage.MEAT) clean = clean.withMeat(DevilRules.MEAT_PORTIONS);
        if (stage == Stage.PASSED || stage == Stage.DEVIL) clean = clean.withClean(DevilRules.CLEAN_TICKS);
        return clean.to(stage, 0);
    }

    private static int stage(CommandSourceStack source, ServerPlayer p, String id) {
        Stage stage = Stage.byId(id);
        if (!stage.id().equals(id)) {
            source.sendFailure(Component.translatable("exam.dorohedoro.command.no_stage", id));
            return 0;
        }
        DevilExam.store(p, at(DevilExam.of(p), stage));
        DevilForm.reconcile(p, DevilExam.of(p));
        source.sendSuccess(() -> Component.translatable("exam.dorohedoro.command.stage", p.getDisplayName(), id), true);
        return 1;
    }

    private static int days(CommandSourceStack source, ServerPlayer p, int days) {
        // The last day is left a second short, so that it ends the way it ends for everyone: on the clock.
        int ticks = Math.min(days * DevilRules.DAY, DevilRules.CLEAN_TICKS - 20);
        DevilExam.store(p, at(DevilExam.of(p), Stage.CLEAN).withClean(ticks));
        source.sendSuccess(() -> Component.translatable("exam.dorohedoro.command.days", p.getDisplayName(), days), true);
        return 1;
    }
}
