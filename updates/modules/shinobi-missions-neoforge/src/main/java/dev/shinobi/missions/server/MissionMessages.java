package dev.shinobi.missions.server;

import dev.shinobi.missions.model.ActiveMission;
import dev.shinobi.missions.model.MissionCatalog;
import dev.shinobi.missions.model.MissionOption;
import dev.shinobi.missions.model.MissionLog;
import dev.shinobi.missions.model.MissionTerms;
import dev.shinobi.missions.model.Rank;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

final class MissionMessages {
    private MissionMessages() {}

    private static MutableComponent link(String label, String command, ChatFormatting color) {
        return Component.literal(" [" + label + "]").withStyle(color)
                .withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, ("/mission " + command).stripTrailing())));
    }

    static void list(ServerPlayer player, MissionCatalog catalog, MissionLog log) {
        player.sendSystemMessage(Component.literal("忍者任务卷轴  ·  选择等级").withStyle(ChatFormatting.GOLD));
        for (Rank rank : Rank.values()) player.sendSystemMessage(link(rank.label(), "list " + rank, ChatFormatting.YELLOW));
        status(player, log);
    }

    static void listRank(ServerPlayer player, MissionCatalog catalog, MissionLog log, Rank rank) {
        player.sendSystemMessage(Component.literal(rank.label() + "  ·  测试击杀 " + catalog.get(rank).kills()
                + "  " + rewards(catalog.get(rank))).withStyle(ChatFormatting.GOLD));
        for (int i = 1; i <= MissionOption.COUNT; i++) {
            var option = catalog.option(rank, i);
            var line = Component.literal(MissionOption.id(rank, i) + "  名称 " + option.name() + "  目标 " + option.target());
            if (log.active().isEmpty()) line.append(link("接取", "accept " + rank + " " + i, ChatFormatting.GREEN));
            player.sendSystemMessage(line);
        }
    }

    static void status(ServerPlayer player, MissionLog log) {
        player.sendSystemMessage(Component.literal("任务积分 " + log.points() + "  ·  已交付 " + log.completed() + " 次")
                .withStyle(ChatFormatting.AQUA));
        if (log.active().isEmpty()) {
            player.sendSystemMessage(Component.literal("当前没有任务。").append(link("打开卷轴", "", ChatFormatting.YELLOW)));
            return;
        }
        ActiveMission active = log.active().get();
        MutableComponent message = Component.literal(active.label() + "  目标 " + active.option().target() + "  测试进度 " + active.counter()
                + "  " + rewards(active.terms()));
        if (active.ready()) message.append(link("交付领奖", "claim", ChatFormatting.GREEN));
        else message.append(link("放弃", "abandon", ChatFormatting.RED));
        player.sendSystemMessage(message);
    }

    static void confirmAbandon(ServerPlayer player, ActiveMission active) {
        player.sendSystemMessage(Component.literal("放弃「" + active.label() + "」将清空本次进度。")
                .withStyle(ChatFormatting.YELLOW)
                .append(link("确认放弃", "abandon confirm " + active.rank() + " " + active.slot(), ChatFormatting.RED)));
    }

    static void progress(ServerPlayer player, ActiveMission active) {
        String text = active.label() + "  " + active.counter();
        if (active.ready()) {
            player.sendSystemMessage(Component.literal(text + "  可交付").withStyle(ChatFormatting.GREEN), true);
            player.sendSystemMessage(Component.literal("讨伐目标已达成！").withStyle(ChatFormatting.GOLD)
                    .append(link("交付领奖", "claim", ChatFormatting.GREEN)));
        } else {
            player.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.YELLOW), true);
        }
    }

    static String rewards(MissionTerms terms) {
        return "经验 +" + terms.experience() + "  积分 +" + terms.points();
    }
}
