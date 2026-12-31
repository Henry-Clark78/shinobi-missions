package dev.shinobi.fire;

import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import shinobi.jutsu.FireballEntity;

/** Preserve the source jutsu's launch, acceleration, twelve-tick growth and explosion. */
public final class GreatFireball {
    public static final float START = 2.1f, FULL = 4.8f;
    private GreatFireball() {}

    public static float diameter(float age) {
        return START + (FULL - START) * Math.clamp(age / 12f, 0f, 1f);
    }

    // A level shot clears flat ground even when fully grown. The centre is
    // slightly above the original projectile origin, as in the original render.
    public static double lift(double diameter) {
        return diameter * .225;
    }

    public static HitResult trace(FireballEntity orb, Predicate<Entity> eligible) {
        float before = diameter(orb.tickCount - 1);
        float after = diameter(orb.tickCount);
        Vec3 start = orb.position().add(0, lift(before), 0);
        Vec3 end = orb.position().add(orb.getDeltaMovement()).add(0, lift(after), 0);
        Entity caster = orb.getOwner();
        return OrbSweep.trace(orb, start, end, before * .5, after * .5,
                victim -> victim != caster && !victim.isSpectator() && victim.isAlive() && eligible.test(victim));
    }
}
