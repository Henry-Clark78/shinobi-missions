package dev.shinobi.clone.client;

import net.minecraft.util.Mth;

/** One seamless stride in vanilla walk time. Angles are measured from vertical,
 * positive behind the player. The other leg samples the same curve half a cycle later.
 */
final class Stride {
    // Support, push-off, trailing heel, recovery, catch. At support the toe
    // moves back about 4.8 model pixels per tick, cancelling forward motion.
    private static final float[] THIGH = {
        -24, -10, 8, 26, 43, 54, 59, 58, 52, 44, 32, 16,
        0, -20, -39, -52, -59, -56, -49, -41, -35, -33, -36, -33
    };
    private static final float[] SHIN = {
        48.2f, 54.9f, 54, 54, 60, 71, 82, 92, 101, 107, 109, 106,
        95, 76, 53, 29, 9, -5, -10, -7, 0, 8, 23, 38
    };

    private Stride() {}

    static float phase(float walkAngle, int side) {
        // Phase zero is mid-stance, a quarter cycle before the rear extreme.
        return Mth.frac(walkAngle / Mth.TWO_PI + (side > 0 ? 0.25f : 0.75f)) * THIGH.length;
    }

    static float thigh(float t) { return sample(THIGH, t); }
    static float shin(float t) { return sample(SHIN, t); }

    private static float sample(float[] keys, float t) {
        int i = (int)t, n = keys.length;
        return Mth.DEG_TO_RAD * Mth.catmullrom(t - i, keys[(i+n-1)%n], keys[i%n],
                keys[(i+1)%n], keys[(i+2)%n]);
    }
}
