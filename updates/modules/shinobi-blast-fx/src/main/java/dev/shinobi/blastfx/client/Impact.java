package dev.shinobi.blastfx.client;

import dev.shinobi.blastfx.BlastFx;
import dev.shinobi.blastfx.mixin.TrailAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import shinobi.jutsu.JutsuDamage;

/** A small fan of sparks when a confirmed direct jutsu hit meets the moving front. */
public final class Impact {
    private Impact() {}

    public static void onDamage(ClientboundDamageEventPacket packet) {
        if (!packet.sourceType().is(JutsuDamage.JUTSU) || packet.sourceCauseId() < 0
                || packet.sourceCauseId() != packet.sourceDirectId() || !BlastFx.enabled()) return;
        Minecraft mc = Minecraft.getInstance();
        ParticleStatus particles = mc.options.particles().get();
        if (mc.level == null || particles == ParticleStatus.MINIMAL) return;
        Entity victim = mc.level.getEntity(packet.entityId());
        if (victim == null || mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(victim.position()) > 32*32
                || !(mc.level.getEntity(packet.sourceCauseId()) instanceof Player caster)) return;

        // The original damage type is shared by several techniques. Match both
        // endpoints to an advancing FlameTrail, allowing for packet ordering.
        Vec3 hit = victim.getBoundingBox().getCenter();
        for (Entity shot : mc.level.getEntities(caster, caster.getBoundingBox().inflate(9), e -> e instanceof TrailAccess)) {
            TrailAccess track = (TrailAccess) shot;
            if (track.blastfx$idle(0) > 2) continue;
            Vec3 forward = shot.getLookAngle();
            Vec3 offset = hit.subtract(shot.position());
            double distance = offset.dot(forward);
            if (distance < 0 || Math.abs(distance - track.blastfx$length()) > 2.1) continue;
            double r = VortexRenderer.radius((float) distance) + 0.5*victim.getBbWidth();
            if (offset.lengthSqr() - distance*distance > r*r) continue;
            Vec3 up = shot.getUpVector(1);
            spray(mc, hit, forward, up, particles == ParticleStatus.DECREASED ? 6 : 12);
            return;
        }
    }

    private static void spray(Minecraft mc, Vec3 hit, Vec3 forward, Vec3 up, int count) {
        Vec3 side = up.cross(forward);
        for (int i = 0; i < count; i++) {
            double angle = i * 2.39996;
            Vec3 radial = up.scale(Math.cos(angle)).add(side.scale(Math.sin(angle)));
            boolean smoke = i % 4 == 2;
            Vec3 point = hit.add(radial.scale(0.30)).subtract(forward.scale(0.23));
            Vec3 velocity = radial.scale(smoke ? 0.115 : 0.17 + (i%3)*0.066)
                    .add(forward.scale(0.052 + 0.035*(i%4))).add(0,0.115,0);
            var particle = mc.particleEngine.createParticle(smoke ? ParticleTypes.SMOKE : ParticleTypes.FLAME,
                    point.x, point.y, point.z, 0,0,0);
            if (particle != null) {
                particle.setParticleSpeed(velocity.x,velocity.y,velocity.z);
                particle.scale(smoke ? 1.35f : 0.82f);
                particle.setLifetime(smoke ? 11 : 6+i%3);
            }
        }
    }
}
