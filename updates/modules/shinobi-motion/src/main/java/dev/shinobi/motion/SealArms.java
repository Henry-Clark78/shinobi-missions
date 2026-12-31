package dev.shinobi.motion;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Rotations of the two cuboids around the view, in the player's local coordinate system. */
public final class SealArms {
    private SealArms() {}

    // First Person Model shifts the skin behind the camera by 0.25 blocks
    // (0.27 while crouching). Vanilla's player model renders at 15/16 scale.
    private static final float SCALE = 16 / .9375f;
    private static final float EYE_Y = 1.501f*16 - 1.62f*SCALE;
    private static final float EYE_Z = -.25f*SCALE;

    public static Vector3f pivot(float x, float y, float z, float aim, float turn, boolean sneak) {
        var position = new Vector3f(x,y-EYE_Y,z-EYE_Z).rotateX(aim).rotateY(turn);
        return position.add(0, sneak ? 1.501f*16 - (1.27f+.125f)*SCALE : EYE_Y,
                sneak ? -.27f*SCALE : EYE_Z);
    }

    static Quaternionf target(int side, float fall, float aim, float turn) {
        return new Quaternionf().rotationZYX(-side*.13f, -side*(1.26f-.57f*fall),
                -2.11f+.34f*fall).rotateLocalX(aim).rotateLocalY(turn);
    }

    // Pull the near end of the sleeve out of the wider frustum. The two
    // wrist ends stay at the same world positions as at the default FOV.
    static float fitSleeve(Vector3f pivot, int side, float fall, float aim, float turn, int fov) {
        float extra = .015f*Math.max(0,fov-70);
        if (extra>0) pivot.add(target(side,fall,aim,turn).transform(new Vector3f(0,-10*extra,0)));
        return 1+extra;
    }

    public static Vector3f orientation(float x, float y, float z, int side, float fall, float aim, float turn, float weight) {
        Quaternionf start = new Quaternionf().rotationZYX(z,y,x);
        Quaternionf end = target(side,fall,aim,turn);
        Quaternionf q = start.slerp(end,weight).normalize();
        // JOML 1.10.5's getEulerAnglesZYX uses an incorrect denominator for X.
        return new Vector3f((float)Math.atan2(2*(q.w*q.x+q.y*q.z),1-2*(q.x*q.x+q.y*q.y)),
                (float)Math.asin(Math.clamp(2*(q.w*q.y-q.z*q.x),-1,1)),
                (float)Math.atan2(2*(q.w*q.z+q.x*q.y),1-2*(q.y*q.y+q.z*q.z)));
    }
}
