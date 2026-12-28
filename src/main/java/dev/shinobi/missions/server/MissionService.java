package dev.shinobi.missions.server;

import dev.shinobi.missions.ShinobiMissions;
import dev.shinobi.missions.model.ActiveMission;
import dev.shinobi.missions.model.MissionCatalog;
import dev.shinobi.missions.model.MissionLog;
import dev.shinobi.missions.model.Rank;
import dev.shinobi.missions.network.BoardPayload;
import dev.shinobi.missions.network.MissionRequest;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;

/** All entry points run on the server thread. Player data is scoped to the save. */
public final class MissionService {
    private static final Logger LOGGER = LoggerFactory.getLogger(ShinobiMissions.ID);
    private static final AttachmentType<MissionLog> LOG = AttachmentRegistry.create(
            ShinobiMissions.id("missions"), b -> b.persistent(MissionLog.CODEC).copyOnDeath());

    private final Path config;
    private MissionCatalog catalog = MissionCatalog.DEFAULT;

    public MissionService(Path config) {
        this.config = config;
    }

    public void start() {
        try {
            catalog = MissionOptions.load(config);
        } catch (IOException error) {
            catalog = MissionCatalog.DEFAULT;
            LOGGER.error("无法读取 {}，本次启动使用默认任务配置，原文件已保留。", config, error);
        }
    }

    int reload(ServerCommandSource source) {
        try {
            catalog = MissionOptions.load(config);
        } catch (IOException error) {
            LOGGER.error("无法重载 {}", config, error);
            source.sendError(Text.literal("重载失败，保留当前配置。" + error.getMessage()));
            return 0;
        }
        for (ServerPlayerEntity player : source.getServer().getPlayerManager().getPlayerList()) {
            sync(player, false);
        }
        source.sendFeedback(() -> Text.literal("任务配置已重载。已接任务仍按原条件结算。"), true);
        return 1;
    }

    public static MissionLog getLog(ServerPlayerEntity player) {
        return player.getAttachedOrElse(LOG, MissionLog.EMPTY);
    }

    public void handle(ServerPlayerEntity player, MissionRequest request) {
        if (request.action() == MissionRequest.Action.OPEN) {
            open(player);
            return;
        }
        Rank rank = request.rank().orElseThrow();
        int slot = request.slot();
        switch (request.action()) {
            case ACCEPT -> accept(player, rank, slot);
            case ABANDON -> abandon(player, rank, slot);
            case CLAIM -> claim(player, rank, slot);
            default -> throw new IllegalStateException("Unexpected action " + request.action());
        }
    }

    int open(ServerPlayerEntity player) {
        if (!sync(player, true)) list(player);
        return 1;
    }

    int list(ServerPlayerEntity player) {
        MissionMessages.list(player, catalog, getLog(player));
        return 1;
    }

    int status(ServerPlayerEntity player) {
        MissionMessages.status(player, getLog(player));
        return 1;
    }

    int list(ServerPlayerEntity player, Rank rank) {
        MissionMessages.listRank(player, catalog, getLog(player), rank);
        return 1;
    }

    int accept(ServerPlayerEntity player, Rank rank, int slot) {
        if (slot < 1 || slot > dev.shinobi.missions.model.MissionOption.COUNT) return reject(player, "无效任务编号。");
        if (!player.isAlive()) return reject(player, "请在重生后接取任务。");
        MissionLog current = getLog(player);
        MissionLog next = current.accept(rank, slot, catalog);
        if (next == current) return reject(player, "已有任务，请先交付或放弃当前任务。");
        player.setAttached(LOG, next);
        player.sendMessage(Text.literal("已接取「" + next.active().orElseThrow().label() + "」  测试击杀 "
                + catalog.get(rank).kills() + " 只敌对生物。").formatted(Formatting.YELLOW));
        sync(player, false);
        return 1;
    }

    int confirmAbandon(ServerPlayerEntity player) {
        var active = getLog(player).active();
        if (active.isEmpty()) return reject(player, "当前没有任务。");
        if (active.get().ready()) return reject(player, "任务已完成，请交付领奖。");
        MissionMessages.confirmAbandon(player, active.get());
        return 1;
    }

    int abandon(ServerPlayerEntity player, Rank expectedRank, int slot) {
        MissionLog current = getLog(player);
        if (current.active().isEmpty()) return reject(player, "当前没有任务。");
        ActiveMission active = current.active().get();
        if (active.rank() != expectedRank || active.slot() != slot) return reject(player, "任务已变更，请重新确认。");
        MissionLog next = current.abandon();
        if (next == current) return reject(player, "任务已完成，请交付领奖。");
        player.setAttached(LOG, next);
        player.sendMessage(Text.literal("已放弃「" + active.label() + "」。").formatted(Formatting.GRAY));
        sync(player, false);
        return 1;
    }

    int claim(ServerPlayerEntity player, Rank expectedRank, int slot) {
        if (!player.isAlive()) return reject(player, "请在重生后领取奖励。");
        MissionLog current = getLog(player);
        if (current.active().isEmpty()) return reject(player, "当前没有可交付的任务。");
        ActiveMission active = current.active().get();
        if (active.rank() != expectedRank || active.slot() != slot) return reject(player, "任务已变更，请重新确认。");
        MissionLog next = current.claim();
        if (next == current) return reject(player, "任务尚未完成。当前进度 " + active.counter());
        // Commit the consumed mission and point total together, before exposing any reward.
        player.setAttached(LOG, next);
        player.addExperience(active.terms().experience());
        player.sendMessage(Text.literal("已交付「" + active.label() + "」  "
                + MissionMessages.rewards(active.terms()) + "  累计积分 " + next.points())
                .formatted(Formatting.GREEN));
        sync(player, false);
        return 1;
    }

    int claim(ServerPlayerEntity player) {
        var active = getLog(player).active();
        return active.isPresent() ? claim(player, active.get().rank(), active.get().slot()) : reject(player, "当前没有可交付的任务。");
    }

    public void onDeath(LivingEntity victim, DamageSource source) {
        if (!(source.getAttacker() instanceof ServerPlayerEntity player) || player.isRemoved()
                || player.isSpectator() || !isTarget(victim)) return;

        MissionLog current = getLog(player);
        MissionLog next = current.recordKill();
        if (next == current) return;
        player.setAttached(LOG, next);
        MissionMessages.progress(player, next.active().orElseThrow());
        sync(player, false);
    }

    private static boolean isTarget(LivingEntity entity) {
        if (entity instanceof PlayerEntity || entity instanceof TameableEntity pet && pet.isTamed()) return false;
        return entity instanceof Monster || entity.getType().getSpawnGroup() == SpawnGroup.MONSTER;
    }

    private int reject(ServerPlayerEntity player, String reason) {
        player.sendMessage(Text.literal(reason).formatted(Formatting.RED));
        sync(player, false);
        return 0;
    }

    private boolean sync(ServerPlayerEntity player, boolean open) {
        if (!ServerPlayNetworking.canSend(player, BoardPayload.ID)) return false;
        ServerPlayNetworking.send(player, new BoardPayload(open, catalog, getLog(player)));
        return true;
    }
}
