package dev.shinobi.fire;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Client interpolation for the accelerating projectile. Late position packets
 * can move the raw entity back a tick. Never move the collision volume here.
 */
public record FlightSegment(Vec3 from, Vec3 to) {
    public interface Holder {
        FlightSegment shinobiFire$flight();
    }

    public static FlightSegment advance(FlightSegment previous, Vec3 position, Vec3 velocity) {
        Vec3 end = position.add(velocity);
        if (previous == null) return new FlightSegment(position, end);
        Vec3 error = position.subtract(previous.to);
        double speed = velocity.length();
        if (speed < .001 || error.lengthSqr() > 9) return new FlightSegment(position, end);
        // Ordinary packet skew is at most one tick. Integrate velocity and
        // absorb small discrepancies gradually, with a bounded correction.
        Vec3 correction = error.scale(.12);
        double bound = .16 * speed;
        if (correction.lengthSqr() > bound*bound) correction = correction.normalize().scale(bound);
        return new FlightSegment(previous.to, previous.to.add(velocity).add(correction));
    }

    public static Vec3 offset(Entity orb, float partial) {
        FlightSegment path = ((Holder)orb).shinobiFire$flight();
        if (path == null) return Vec3.ZERO;
        Vec3 vanilla = new Vec3(orb.xOld, orb.yOld, orb.zOld).lerp(orb.position(), partial);
        return path.from.lerp(path.to, partial).subtract(vanilla);
    }
}
