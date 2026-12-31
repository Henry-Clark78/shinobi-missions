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
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

import java.util.Arrays;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class MissionCommands {
    private MissionCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, MissionService missions) {
        dispatcher.register(literal("mission")
                .executes(ctx -> missions.open(ctx.getSource().getPlayerOrException()))
                .then(literal("list").executes(ctx -> missions.list(ctx.getSource().getPlayerOrException()))
                        .then(rankArgument().executes(ctx -> missions.list(ctx.getSource().getPlayerOrException(), rank(ctx)))))
                .then(literal("status").executes(ctx -> missions.status(ctx.getSource().getPlayerOrException())))
                .then(literal("accept").then(rankArgument()
                        .executes(ctx -> missions.accept(ctx.getSource().getPlayerOrException(), rank(ctx), 1))
                        .then(argument("slot", IntegerArgumentType.integer(1, MissionOption.COUNT))
                                .executes(ctx -> missions.accept(ctx.getSource().getPlayerOrException(), rank(ctx),
                                        IntegerArgumentType.getInteger(ctx, "slot"))))))
                .then(literal("claim").executes(ctx -> missions.claim(ctx.getSource().getPlayerOrException())))
                .then(literal("abandon")
                        .executes(ctx -> missions.confirmAbandon(ctx.getSource().getPlayerOrException()))
                        .then(literal("confirm").then(rankArgument()
                                .executes(ctx -> missions.abandon(ctx.getSource().getPlayerOrException(), rank(ctx), 1))
                        .then(argument("slot", IntegerArgumentType.integer(1, MissionOption.COUNT))
                                .executes(ctx -> missions.abandon(ctx.getSource().getPlayerOrException(), rank(ctx),
                                        IntegerArgumentType.getInteger(ctx, "slot")))))))
                .then(literal("reload")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> missions.reload(ctx.getSource()))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> rankArgument() {
        return argument("rank", StringArgumentType.word()).suggests((ctx, builder) ->
                SharedSuggestionProvider.suggest(Arrays.stream(Rank.values()).map(Rank::name), builder));
    }

    private static Rank rank(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return Rank.parse(StringArgumentType.getString(context, "rank")).orElseThrow(() ->
                new SimpleCommandExceptionType(Component.literal("请选择 D、C、B、A 或 S 级。")).create());
    }
}
