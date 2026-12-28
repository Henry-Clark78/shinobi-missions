package dev.shinobi.missions.server;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.shinobi.missions.model.MissionOption;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import dev.shinobi.missions.model.Rank;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

import java.util.Arrays;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public final class MissionCommands {
    private MissionCommands() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, MissionService missions) {
        dispatcher.register(literal("mission")
                .executes(ctx -> missions.open(ctx.getSource().getPlayerOrThrow()))
                .then(literal("list").executes(ctx -> missions.list(ctx.getSource().getPlayerOrThrow()))
                        .then(rankArgument().executes(ctx -> missions.list(ctx.getSource().getPlayerOrThrow(), rank(ctx)))))
                .then(literal("status").executes(ctx -> missions.status(ctx.getSource().getPlayerOrThrow())))
                .then(literal("accept").then(rankArgument()
                        .executes(ctx -> missions.accept(ctx.getSource().getPlayerOrThrow(), rank(ctx), 1))
                        .then(argument("slot", IntegerArgumentType.integer(1, MissionOption.COUNT))
                                .executes(ctx -> missions.accept(ctx.getSource().getPlayerOrThrow(), rank(ctx),
                                        IntegerArgumentType.getInteger(ctx, "slot"))))))
                .then(literal("claim").executes(ctx -> missions.claim(ctx.getSource().getPlayerOrThrow())))
                .then(literal("abandon")
                        .executes(ctx -> missions.confirmAbandon(ctx.getSource().getPlayerOrThrow()))
                        .then(literal("confirm").then(rankArgument()
                                .executes(ctx -> missions.abandon(ctx.getSource().getPlayerOrThrow(), rank(ctx), 1))
                        .then(argument("slot", IntegerArgumentType.integer(1, MissionOption.COUNT))
                                .executes(ctx -> missions.abandon(ctx.getSource().getPlayerOrThrow(), rank(ctx),
                                        IntegerArgumentType.getInteger(ctx, "slot")))))))
                .then(literal("reload")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .executes(ctx -> missions.reload(ctx.getSource()))));
    }

    private static RequiredArgumentBuilder<ServerCommandSource, String> rankArgument() {
        return argument("rank", StringArgumentType.word()).suggests((ctx, builder) ->
                CommandSource.suggestMatching(Arrays.stream(Rank.values()).map(Rank::name), builder));
    }

    private static Rank rank(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        return Rank.parse(StringArgumentType.getString(context, "rank")).orElseThrow(() ->
                new SimpleCommandExceptionType(Text.literal("请选择 D、C、B、A 或 S 级。")).create());
    }
}
