package dev.shinobi.blastfx.mixin;

import dev.shinobi.blastfx.BlastFx;
import dev.shinobi.blastfx.client.Impact;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import shinobi.jutsu.ClientJutsu;

/** The stock burst is only 0.65 blocks from the eye. Keep its spiral, but clear the reticle. */
@Mixin(ClientPacketListener.class)
abstract class ClientEffectsMixin {
    @Inject(method = "handleDamageEvent", at = @At("TAIL"))
    private void blastfx$impact(ClientboundDamageEventPacket packet, CallbackInfo ci) {
        Impact.onDamage(packet);
    }

    @Inject(method = "handleParticleEvent", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ClientboundLevelParticlesPacket;getCount()I",
            ordinal = 0), cancellable = true)
    private void blastfx$windup(ClientboundLevelParticlesPacket packet, CallbackInfo ci) {
        // Marker from BlastWaveJutsu.windup, after the vanilla client-thread check.
        if (packet.getParticle() != ParticleTypes.SMALL_FLAME || packet.getCount() != 3
                || packet.getMaxSpeed() != 0.005f || packet.getXDist() != 0.03f
                || packet.getYDist() != 0.03f || packet.getZDist() != 0.03f
                || !BlastFx.enabled() || !"blast_wave".equals(ClientJutsu.selectedId())) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.getCameraEntity() != mc.player || !mc.options.getCameraType().isFirstPerson()) return;
        Vec3 origin = mc.player.getEyePosition();
        Vec3 look = mc.player.getLookAngle();
        Vec3 relative = new Vec3(packet.getX(), packet.getY(), packet.getZ()).subtract(origin);
        double depth = relative.dot(look);
        if (depth < 0.18 || depth > 1.15 || relative.lengthSqr() > 1.56) return;
        ci.cancel();
        if (mc.options.particles().get() == ParticleStatus.MINIMAL) return;
        Vec3 offset = relative.subtract(look.scale(depth));
        double r = offset.length();
        if (r < 0.015) return;
        Vec3 radial = offset.scale(1.0 / r);
        Vec3 tangent = radial.cross(look);
        Vec3 center = origin.add(look.scale(1.25));
        for (int i = 0; i < 2; i++) {
            Vec3 p = center.add(radial.scale(0.20 + r * 0.93)).subtract(tangent.scale(0.085 * i));
            Vec3 v = tangent.scale(0.038).add(look.scale(0.046)).subtract(radial.scale(0.019));
            var flame = mc.particleEngine.createParticle(ParticleTypes.SMALL_FLAME, p.x, p.y, p.z, v.x, v.y, v.z);
            if (flame != null) {
                flame.scale(i == 0 ? 0.54f : 0.29f);
                flame.setLifetime(i == 0 ? 5 : 3);
            }
        }
    }
}
