package dev.shinobi.amaterasu;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import shinobi.jutsu.JutsuDamage;

import java.util.UUID;

// Ordinary fire ticks are cleared by water. Keep the source on the victim instead,
// including through chunk unloads, and let NeoForge sync it to tracking clients.
final class Burn {
    private static final float DAMAGE = 4;

    static boolean canBurn(ServerPlayer player, LivingEntity target) {
        if (target == player || !target.isAlive() || target.isSpectator() || player.isAlliedTo(target)) return false;
        if (target instanceof TamableAnimal pet && pet.isOwnedBy(player)) return false;
        return !(target instanceof Player other) || (!other.isCreative() && player.canHarmPlayer(other));
    }

    static void ignite(ServerPlayer caster, LivingEntity target, float impact) {
        if (!canBurn(caster, target)) return;
        if (!target.hasData(AmaterasuMod.BURN)) {
            target.setData(AmaterasuMod.BURN, caster.getUUID());
            target.getPersistentData().putLong(AmaterasuMod.ID + "_next", target.level().getGameTime() + 20);
        }
        target.hurt(JutsuDamage.source(target.level(), caster, caster), impact);
    }

    static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity target) || !(target.level() instanceof ServerLevel level)) return;
        UUID id = target.getExistingDataOrNull(AmaterasuMod.BURN);
        if (id == null) return;
        var data = target.getPersistentData();
        String next = AmaterasuMod.ID + "_next";
        if (target.isAlive() && level.getGameTime() < data.getLong(next)) return;
        ServerPlayer caster = level.getServer().getPlayerList().getPlayer(id);
        if (!target.isAlive() || target.isSpectator() || target instanceof Player p && p.isCreative()
                || caster != null && !canBurn(caster, target)) {
            target.removeData(AmaterasuMod.BURN);
            data.remove(next);
            return;
        }
        data.putLong(next, level.getGameTime() + 20);
        if (caster != null && caster.level() != level) caster = null;
        target.hurt(JutsuDamage.source(level, caster, caster), DAMAGE);
    }
}
