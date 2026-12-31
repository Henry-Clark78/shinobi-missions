package dev.shinobi.clone;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import shinobi.core.Shinobi;
import shinobi.jutsu.JutsuPlayerData;
import shinobi.jutsu.JutsuService;

/** The server tracks a formation per owner. Each member has its own lifetime. */
public final class Clones {
    private static final Map<ServerPlayer, Clones> ACTIVE = new IdentityHashMap<>();
    private final ServerPlayer owner;
    private final List<Shadow> members = new ArrayList<>();
    private int hits;
    private boolean closing;

    private Clones(ServerPlayer owner) { this.owner = owner; }

    private static boolean funded(ServerPlayer player) {
        if (Rules.canAfford(Shinobi.chakra(player))) return true;
        JutsuService.message(player, "查克拉不足，影分身需要 " + Rules.COST + " 点", ChatFormatting.GOLD);
        return false;
    }

    public static boolean handleRequest(ServerPlayer player) {
        if (player.isShiftKeyDown()) {
            var group = ACTIVE.get(player);
            if (group != null) group.dismiss(true);
            else JutsuService.message(player, "没有可收回的影分身", ChatFormatting.GRAY);
            return true;
        }
        if (!JutsuPlayerData.isLearned(player, Rules.TECHNIQUE)) return false;
        if (player.isSpectator()) return true;
        // Let the normal cooldown message take precedence while it is ticking.
        return JutsuPlayerData.cooldown(player, Rules.TECHNIQUE) == 0 && !funded(player);
    }

    static boolean summon(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || Shinobi.isMeditating(player)
                || !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()
                || !JutsuPlayerData.isLearned(player, Rules.TECHNIQUE)
                || JutsuPlayerData.cooldown(player, Rules.TECHNIQUE) > 0 || !funded(player)) return false;

        var group = ACTIVE.get(player);
        if (group == null) group = new Clones(player);
        if (group.closing) return false;
        int slot = group.members.size();
        var feet = Landing.find(player, slot);
        if (feet == null) {
            JutsuService.message(player, "周围没有能让分身落脚的空间", ChatFormatting.GOLD);
            return false;
        }
        var level = player.serverLevel();
        var copy = new Shadow(ShinobiClone.SHADOW.get(), level);
        copy.prepare(group, player, feet, slot);
        if (!level.addFreshEntity(copy) || !copy.isAlive()) return false;
        // EntityJoinLevelEvent can cancel the spawn or change the balance.
        // Never let Shinobi.spend cover a shortfall with the owner's health.
        if (!funded(player) || !Shinobi.spend(player, Rules.COST)) {
            copy.discard();
            return false;
        }
        group.members.add(copy);
        ACTIVE.put(player, group);
        player.setData(ShinobiClone.COUNT, group.members.size());
        Smoke.burst(copy, true);
        return true;
    }

    void recordHit() { hits++; }

    void departed(Shadow copy) {
        int slot = members.indexOf(copy);
        if (slot < 0) return;
        // Close a gap with the last member. Never respawn or reset its age.
        var last = members.removeLast();
        if (slot < members.size()) {
            members.set(slot, last);
            last.formationSlot(slot);
        }
        if (members.isEmpty()) ACTIVE.remove(owner, this);
        if (!closing) syncCount();
    }

    private void syncCount() {
        if (!owner.isAlive() || owner.isRemoved()) return;
        owner.setData(ShinobiClone.COUNT, members.size());
        if (members.isEmpty()) {
            String memory = hits == 0 ? "" : "  ·  命中 " + hits + " 次";
            JutsuService.message(owner, "影分身解除" + memory, ChatFormatting.AQUA);
        }
    }

    private void dismiss(boolean tell) {
        if (closing) return;
        closing = true;
        for (var copy : List.copyOf(members)) copy.disperse();
        if (tell) syncCount();
        else if (!owner.isRemoved()) owner.setData(ShinobiClone.COUNT, 0);
    }

    static void close(Player player) {
        var group = ACTIVE.get(player);
        if (group != null) group.dismiss(false);
    }

    static void stop(MinecraftServer server) {
        for (var group : List.copyOf(ACTIVE.values())) {
            if (group.owner.getServer() == server) group.dismiss(false);
        }
    }
}
