package dev.shinobi.fire;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import shinobi.core.Shinobi;
import shinobi.jutsu.Jutsu;
import shinobi.jutsu.JutsuNature;

public final class PhoenixFire extends Jutsu {
    public static final int COOLDOWN = 100;
    public static final int SPACING = 2;
    private record Volley(int start, int next) {}
    private static final Map<ServerPlayer, Volley> ACTIVE = new WeakHashMap<>();

    PhoenixFire() {
        super(FireStyle.PHOENIX, "火遁·凤仙火术", 24, COOLDOWN);
    }

    @Override
    public JutsuNature nature() { return JutsuNature.FIRE; }

    @Override
    public void windup(ServerPlayer caster, int tick) {
        if (tick == 0) {
            caster.serverLevel().playSound(null, caster.blockPosition(), SoundEvents.FIRE_AMBIENT,
                    SoundSource.PLAYERS, .32f, 1.8f);
        }
        if (tick < 12 || (tick & 1) != 0) return;
        Vec3 mouth = caster.getEyePosition().add(caster.getLookAngle().scale(.52)).add(0, -.13, 0);
        // A particle at one's own mouth fills the first-person crosshair.
        var level = caster.serverLevel();
        for (var other : level.players()) {
            if (other != caster && other.distanceToSqr(caster) < 32 * 32) {
                level.sendParticles(other, tick < 16 ? ParticleTypes.SMOKE : ParticleTypes.SMALL_FLAME, false,
                        mouth.x, mouth.y, mouth.z, 1, .045, .03, .045, .004);
            }
        }
    }

    @Override
    public boolean cast(ServerPlayer caster) {
        if (!canContinue(caster) || !PhoenixSpark.launch(caster, 0)) return false;
        ACTIVE.put(caster, new Volley(caster.tickCount, 1));
        return true;
    }

    private static boolean canContinue(ServerPlayer caster) {
        return caster.isAlive() && !caster.isSpectator() && !caster.isRemoved() && !Shinobi.isMeditating(caster);
    }

    // The upstream service pays for one cast and starts its cooldown once.
    // A new mouth position and aim are sampled on each release, never in a dimension left behind.
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer caster)) return;
        Volley volley = ACTIVE.get(caster);
        if (volley == null) return;
        if (!canContinue(caster)) {
            ACTIVE.remove(caster);
            return;
        }
        if (caster.tickCount - volley.start < volley.next * SPACING) return;
        PhoenixSpark.launch(caster, volley.next);
        if (volley.next + 1 >= Fan.COUNT) ACTIVE.remove(caster);
        else ACTIVE.put(caster, new Volley(volley.start, volley.next + 1));
    }

    static void logout(PlayerEvent.PlayerLoggedOutEvent event) { ACTIVE.remove(event.getEntity()); }
    static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent event) { ACTIVE.remove(event.getEntity()); }
}
