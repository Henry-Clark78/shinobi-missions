package dev.shinobi.motion;

/** Shared model geometry. Angles are in radians and lengths in model pixels. */
public final class SummonContact {
    private SummonContact() {}
    public static final String ID = "summoning";
    public static final int TOUCH = 13;
    public static final float THIGH = -.30f;
    public static final float ARM = .43f;
    public static final float INWARD = .33f;
    public static final float HIP_Z = 1.65f;
    public static final float TWIST = .49f;
    public static final float HIP_HEIGHT = (float)(6*Math.cos(THIGH)+2);
    // Turn around the spine to drop the pressing shoulder and raise the trailing one.
    // Solve hip + 10 cos(lean) - offset sin(lean) = wrist height for a planted hand.
    private static final double OFFSET = 5*Math.sin(TWIST);
    private static final double WRIST = 10*Math.cos(ARM)+2*Math.sin(ARM);
    public static final float LEAN = (float)(Math.acos((WRIST-HIP_HEIGHT)/Math.hypot(10,OFFSET))-Math.atan2(OFFSET,10));
    private static final double TIP = 10*Math.sin(ARM) + 2*Math.cos(ARM);
    private static final double SCALE = .9375 / 16;
    public static final double FORWARD = (10*Math.sin(LEAN)-HIP_Z + OFFSET*Math.cos(LEAN)
            + TIP*Math.cos(INWARD) + Math.sin(INWARD))*SCALE;
    public static final double ACROSS = (5*Math.cos(TWIST) + Math.cos(INWARD) - TIP*Math.sin(INWARD))*SCALE;
}
