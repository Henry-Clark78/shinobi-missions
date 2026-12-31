package dev.shinobi.amaterasu;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import shinobi.jutsu.Jutsu;
import shinobi.jutsu.JutsuNature;
import shinobi.jutsu.JutsuService;

public final class Amaterasu extends Jutsu {
    private static final double RANGE = 32;

    public Amaterasu() {
        super(AmaterasuMod.TECHNIQUE, "瞳术·天照", 45, 240);
    }

    @Override
    public JutsuNature nature() { return JutsuNature.FIRE; }

    @Override
    public void windup(ServerPlayer player, int tick) {
        if (tick != 0 || player.isSpectator()) return;
        AmaterasuMod.beginFocus(player);
        player.playNotifySound(SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.32f, 1.8f);
    }

    @Override
    public boolean cast(ServerPlayer player) {
        AmaterasuMod.releaseFocus(player);
        if (player.isSpectator() || !player.isAlive()) return false;
        var level = player.serverLevel();
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(RANGE));
        var block = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 limit = block.getLocation();
        var hit = ProjectileUtil.getEntityHitResult(player, start, limit, new AABB(start, limit).inflate(1),
                entity -> entity instanceof LivingEntity && entity.isAlive() && entity.isPickable()
                        && !entity.isSpectator(), start.distanceToSqr(limit));
        LivingEntity target = hit == null ? null : (LivingEntity) hit.getEntity();
        if (target == null && block.getType() == HitResult.Type.MISS) {
            JutsuService.message(player, "天照 · 视线内没有落点", ChatFormatting.GRAY);
            return true;
        }
        if (target != null && !Burn.canBurn(player, target)) {
            JutsuService.message(player, "天照 · 目标受保护", ChatFormatting.GRAY);
            return true;
        }
        Vec3 impact = hit == null ? limit.add(Vec3.atLowerCornerOf(block.getDirection().getNormal()).scale(0.04))
                : hit.getLocation();
        if (target != null) Burn.ignite(player, target, 6);
        else if (!BlackFlame.place(player, block.getBlockPos(), block.getDirection())) return false;
        level.playSound(null, impact.x, impact.y, impact.z, SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.85f, 0.67f);
        level.sendParticles(ParticleTypes.SMOKE, impact.x, impact.y, impact.z, 4, 0.24, 0.22, 0.24, 0.04);
        return true;
    }
}
