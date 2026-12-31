package dev.shinobi.fire;

import java.util.Random;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Runs without the client, a test world, or a game account. */
public final class FlightChecks {
    private static void near(double expected, double actual) {
        if (!(Math.abs(expected - actual) < 1.e-5)) throw new AssertionError(expected + " != " + actual);
    }

    private static void fan() {
        var eye = new Vec3(.5, -58.38, .5);
        assert Fan.COUNT == 7;
        for (float yaw : new float[] {0, 35, -67, 180}) {
            for (double pitch : new double[] {0, 45, -42, -90, 90}) {
                double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
                var aim = new Vec3(-Math.sin(y)*Math.cos(p), -Math.sin(p), Math.cos(y)*Math.cos(p));
                var right = new Vec3(-Math.cos(y), 0, -Math.sin(y));
                var middle = Fan.aim(eye, aim, yaw, 0);
                near(0, middle.at(32).distanceTo(middle.mouth().add(aim.scale(32))));
                double[] offsets = new double[Fan.COUNT];
                for (int i = 0; i < Fan.COUNT; i++) {
                    var path = Fan.aim(eye, aim, yaw, i);
                    near(0, path.at(0).distanceTo(middle.mouth()));
                    near(0, path.spread().dot(aim));
                    near(0, path.at(40).distanceTo(path.at(36)));
                    near(0, path.at(-4).distanceTo(path.mouth()));
                    double last = 0;
                    for (double z = .1; z <= 36; z += .1) {
                        var pos = path.at(z);
                        near(z, pos.subtract(path.mouth()).dot(aim));
                        double offset = pos.distanceTo(middle.at(z));
                        assert offset >= last;
                        last = offset;
                    }
                    // The fan reaches a constant lateral velocity after six blocks.
                    Vec3 before = path.at(6).subtract(path.at(5.999)).scale(1000);
                    Vec3 after = path.at(6.001).subtract(path.at(6)).scale(1000);
                    near(0, before.distanceTo(after));
                    offsets[i] = path.at(18).subtract(middle.at(18)).dot(right);
                }
                for (int i = 1; i < 7; i += 2) {
                    near(0, offsets[i] + offsets[i+1]);
                    assert offsets[i] < 0;
                }
                assert offsets[6] > 4.5 && offsets[6] > offsets[2] && offsets[2] > offsets[4];
            }
        }
    }

    private static void growth() {
        near(2.1, GreatFireball.diameter(-1));
        near(2.1, GreatFireball.diameter(0));
        near(3.45, GreatFireball.diameter(6));
        near(4.8, GreatFireball.diameter(12));
        near(4.8, GreatFireball.diameter(250));
        for (int i = 0; i <= 24; i++) {
            double d = GreatFireball.diameter(i * .5f);
            assert 1.62 + GreatFireball.lift(d) - d * .5 > .29;
        }
    }

    private static void interpolation() {
        var actual = new Vec3(.5, -58.38, 1.3);
        var previous = actual;
        FlightSegment flight = null;
        double speed = 1;
        for (int i = 0; i < 54; i++) {
            Vec3 sample = i%3 == 1 ? previous : actual;
            var next = FlightSegment.advance(flight, sample, new Vec3(0, 0, speed));
            if (flight != null) near(0, next.from().distanceTo(flight.to()));
            double shown = next.to().z - next.from().z;
            assert shown >= .839*speed && shown <= 1.161*speed;
            assert next.from().distanceTo(actual) < speed;
            previous = actual;
            actual = actual.add(0, 0, speed);
            speed = (speed + .1) * .95;
            flight = next;
        }
        // A teleport should not draw a streak across the intervening blocks.
        near(0, FlightSegment.advance(flight, Vec3.ZERO, new Vec3(0, 0, 1)).from().length());
    }

    private static void contacts() {
        var wall = new AABB(4,-1,-1, 5,1,1);
        var v = new Vec3(6,0,0);
        var origin = Vec3.ZERO;
        near(.5, OrbSweep.contact(wall, origin, v, 1, 1));
        near(.5, OrbSweep.contact(wall, origin, v, .5, 1.5));
        near(0, OrbSweep.contact(wall, new Vec3(4.5,0,0), v, .1, .1));
        near(1, OrbSweep.contact(wall, new Vec3(-3,0,0), v, 1, 1));
        near(.5, OrbSweep.contact(wall, new Vec3(2,0,0), origin, 1, 3));
        near(.5, OrbSweep.contact(new AABB(4.5,-1,-1,4.503,1,1), origin, new Vec3(8,0,0), .5,.5));
        assert !Double.isFinite(OrbSweep.contact(wall, origin, v.reverse(), 1, 1));
        assert !Double.isFinite(OrbSweep.contact(wall, new Vec3(0,1.8,1.8), v, 1, 1));
        near((4 - Math.sqrt(.5))/6, OrbSweep.contact(wall, new Vec3(0,1.5,1.5), v, 1, 1));
        assert Double.isFinite(OrbSweep.contact(wall, new Vec3(0,2,0), v, 1, 1));
        // Independent dense point sampling catches tunnelling or accidental
        // substitution of the swept AABB for the actual sphere.
        var rng = new Random(27482);
        int hits = 0, misses = 0;
        for (int i = 0; i < 1024; i++) {
            Vec3 start = new Vec3(rng.nextDouble(-1,1), rng.nextDouble(-4,4), rng.nextDouble(-4,4));
            Vec3 delta = new Vec3(rng.nextDouble(3,10), rng.nextDouble(-3,3), rng.nextDouble(-3,3));
            double r0 = rng.nextDouble(.25,2.4);
            double r1 = r0 + rng.nextDouble(0,.15);
            double actual = OrbSweep.contact(wall, start, delta, r0, r1);
            int steps = 2048;
            double first = Double.POSITIVE_INFINITY;
            for (int k = 0; k <= steps; k++) {
                double t = (double) k / steps, r = r0 + t*(r1-r0);
                if (wall.distanceToSqr(start.add(delta.scale(t))) <= r*r) { first = t; break; }
            }
            if (Double.isFinite(first)) {
                hits++;
                assert actual >= 0 && actual <= first + 1.e-6 && first - actual < .0006 : "first contact " + i;
            } else misses++;
            if (Double.isFinite(actual)) {
                double gap = Math.sqrt(wall.distanceToSqr(start.add(delta.scale(actual)))) - (r0+actual*(r1-r0));
                assert gap <= 1.1e-6 && actual <= 1 : "false hit " + i;
            }
        }
        assert hits > 200 && misses > 200;
        System.out.println("Checked 20 orientations, growth, grazing, thin walls and 1024 random sweeps.");
    }

    public static void main(String[] args) {
        if (!FlightChecks.class.desiredAssertionStatus()) throw new AssertionError("Assertions disabled");
        fan();
        growth();
        interpolation();
        contacts();
    }
}
