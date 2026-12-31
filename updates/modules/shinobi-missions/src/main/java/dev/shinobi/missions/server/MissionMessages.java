package dev.shinobi.missions.server;

import dev.shinobi.missions.model.ActiveMission;
import dev.shinobi.missions.model.MissionCatalog;
import dev.shinobi.missions.model.MissionOption;
import dev.shinobi.missions.model.MissionLog;
import dev.shinobi.missions.model.MissionTerms;
import dev.shinobi.missions.model.Rank;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

final class MissionMessages {
    private MissionMessages() {}

    private static MutableText link(String label, String command, Formatting color) {
        return Text.literal(" [" + label + "]").formatted(color)
                .styled(style -> style.withClickEvent(new ClickEvent.RunCommand(("/mission " + command).stripTrailing())));
    }

    static void list(ServerPlayerEntity player, MissionCatalog catalog, MissionLog log) {
        player.sendMessage(Text.literal("忍者任务卷轴  ·  选择等级").formatted(Formatting.GOLD));
        for (Rank rank : Rank.values()) player.sendMessage(link(rank.label(), "list " + rank, Formatting.YELLOW));
        status(player, log);
    }

    static void listRank(ServerPlayerEntity player, MissionCatalog catalog, MissionLog log, Rank rank) {
        player.sendMessage(Text.literal(rank.label() + "  ·  测试击杀 " + catalog.get(rank).kills()
                + "  " + rewards(catalog.get(rank))).formatted(Formatting.GOLD));
        for (int i = 1; i <= MissionOption.COUNT; i++) {
            var option = catalog.option(rank, i);
            var line = Text.literal(MissionOption.id(rank, i) + "  名称 " + option.name() + "  目标 " + option.target());
            if (log.active().isEmpty()) line.append(link("接取", "accept " + rank + " " + i, Formatting.GREEN));
            player.sendMessage(line);
        }
    }

    static void status(ServerPlayerEntity player, MissionLog log) {
        player.sendMessage(Text.literal("任务积分 " + log.points() + "  ·  已交付 " + log.completed() + " 次")
                .formatted(Formatting.AQUA));
        if (log.active().isEmpty()) {
            player.sendMessage(Text.literal("当前没有任务。").append(link("打开卷轴", "", Formatting.YELLOW)));
            return;
        }
        ActiveMission active = log.active().get();
        MutableText message = Text.literal(active.label() + "  目标 " + active.option().target() + "  测试进度 " + active.counter()
                + "  " + rewards(active.terms()));
        if (active.ready()) message.append(link("交付领奖", "claim", Formatting.GREEN));
        else message.append(link("放弃", "abandon", Formatting.RED));
        player.sendMessage(message);
    }

    static void confirmAbandon(ServerPlayerEntity player, ActiveMission active) {
        player.sendMessage(Text.literal("放弃「" + active.label() + "」将清空本次进度。")
                .formatted(Formatting.YELLOW)
                .append(link("确认放弃", "abandon confirm " + active.rank() + " " + active.slot(), Formatting.RED)));
    }

    static void progress(ServerPlayerEntity player, ActiveMission active) {
        String text = active.label() + "  " + active.counter();
        if (active.ready()) {
            player.sendMessage(Text.literal(text + "  可交付").formatted(Formatting.GREEN), true);
            player.sendMessage(Text.literal("讨伐目标已达成！").formatted(Formatting.GOLD)
                    .append(link("交付领奖", "claim", Formatting.GREEN)));
        } else {
            player.sendMessage(Text.literal(text).formatted(Formatting.YELLOW), true);
        }
    }

    static String rewards(MissionTerms terms) {
        return "经验 +" + terms.experience() + "  积分 +" + terms.points();
    }
}
