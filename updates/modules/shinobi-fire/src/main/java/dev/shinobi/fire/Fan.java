package dev.shinobi.fire;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

/** A fire seed starts near the aim line, then peels away along its own lane. */
public record Fan(Vec3 mouth, Vec3 forward, Vec3 spread) {
    private static final double[] YAW = {0, -10, 10, -5, 5, -17, 17};
    private static final double[] LIFT = {0, 2.7, -2.0, -3.8, 3.9, -.7, 1.4};
    public static final int COUNT = YAW.length;
    public static final double SPEED = 1.22;
    public static final double RANGE = 36;
    private static final double OPEN_DISTANCE = 6;

    public static Fan aim(Vec3 eye, Vec3 forward, float yaw, int index) {
        double angle = Math.toRadians(yaw);
        Vec3 right = new Vec3(-Math.cos(angle), 0, -Math.sin(angle));
        Vec3 up = right.cross(forward).normalize();
        Vec3 mouth = eye.add(forward.scale(.12)).subtract(up.scale(.13));
        Vec3 spread = right.scale(Math.tan(Math.toRadians(YAW[index])))
                .add(up.scale(Math.tan(Math.toRadians(LIFT[index]))));
        return new Fan(mouth, forward, spread);
    }

    public Vec3 at(double distance) {
        double z = Math.clamp(distance, 0, RANGE);
        double t = Math.min(1, z / OPEN_DISTANCE);
        // Integral of smoothstep. Lateral speed has no discontinuity at the end of the fan.
        double eased = OPEN_DISTANCE * t*t*t * (1 - .5*t) + Math.max(0, z - OPEN_DISTANCE);
        return mouth.add(forward.scale(z)).add(spread.scale(.18*z + .82*eased));
    }

    private static void vector(RegistryFriendlyByteBuf out, Vec3 v) {
        out.writeDouble(v.x).writeDouble(v.y).writeDouble(v.z);
    }

    private static Vec3 vector(RegistryFriendlyByteBuf in) {
        return new Vec3(in.readDouble(), in.readDouble(), in.readDouble());
    }

    void write(RegistryFriendlyByteBuf out) {
        vector(out, mouth);
        vector(out, forward);
        vector(out, spread);
    }

    static Fan read(RegistryFriendlyByteBuf in) {
        return new Fan(vector(in), vector(in), vector(in));
    }
}
