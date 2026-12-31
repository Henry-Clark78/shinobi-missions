package dev.shinobi.fire;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Finds the first surface touched by a sphere, including growth during the tick.
 * Ordinary projectile ray casts only check the centre line against solid blocks.
 */
public final class OrbSweep {
    private static final double EPS = 1e-6;
    private OrbSweep() {}

    public static HitResult trace(Entity orb, Vec3 from, Vec3 to, double initialRadius, double radius,
                                  Predicate<Entity> allowed) {
        var level = orb.level();
        Vec3 motion = to.subtract(from);
        AABB volume = new AABB(from, to).inflate(Math.max(initialRadius, radius) + EPS);
        double first = Double.POSITIVE_INFINITY;
        HitResult result = null;
        // Query actual shapes, so a half slab, fence or doorway isn't a solid cube.
        for (VoxelShape shape : level.getBlockCollisions(orb, volume)) {
            for (AABB box : shape.toAabbs()) {
                double t = contact(box, from, motion, initialRadius, radius);
                if (t >= first) continue;
                first = t;
                Vec3 center = from.lerp(to, t);
                Vec3 surface = nearest(box, center);
                Vec3 normal = center.subtract(surface);
                if (normal.lengthSqr() < EPS) normal = motion.reverse();
                Direction side = Direction.getNearest(normal.x, normal.y, normal.z);
                BlockPos block = BlockPos.containing(surface.lerp(box.getCenter(), EPS));
                result = new BlockHitResult(surface, side, block, box.contains(center));
            }
        }
        for (Entity target : level.getEntities(orb, volume, allowed)) {
            var box = target.getBoundingBox();
            double t = contact(box, from, motion, initialRadius, radius);
            if (t + EPS >= first) continue;
            first = t;
            result = new EntityHitResult(target, nearest(box, from.lerp(to, t)));
        }
        return result;
    }

    private static Vec3 nearest(AABB box, Vec3 p) {
        return new Vec3(Math.clamp(p.x, box.minX, box.maxX),
                Math.clamp(p.y, box.minY, box.maxY), Math.clamp(p.z, box.minZ, box.maxZ));
    }

    // Distance to a convex box minus the linearly interpolated radius is convex.
    // Each tangent reaches zero no later than the real first contact. This avoids
    // damage through empty box corners and does not skip thin blocks at high speed.
    static double contact(AABB box, Vec3 from, Vec3 velocity, double r0, double r1) {
        double t = 0;
        double growth = r1 - r0;
        for (int step = 0; step < 20; step++) {
            Vec3 center = from.add(velocity.scale(t));
            Vec3 gap = center.subtract(nearest(box, center));
            double length = gap.length();
            double remaining = length - r0 - t * growth;
            if (remaining <= EPS) return Math.min(t, 1);
            double closing = growth - gap.dot(velocity) / length;
            if (closing <= 0) break;
            t += remaining / closing;
            if (t > 1 + EPS) break;
        }
        return Double.POSITIVE_INFINITY;
    }
}
