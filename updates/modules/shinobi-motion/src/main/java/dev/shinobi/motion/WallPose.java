package dev.shinobi.motion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import static dev.shinobi.motion.SealAnimation.ease;

/** A four-point stance using the unmodified, rigid Minecraft limb lengths. */
final class WallPose {
    private static final float LEAN = 1.50f;
    private static final float REACH = 0.89f;
    private static final float HAND_HEIGHT = 10*Mth.cos(REACH) + 2*Mth.sin(REACH);
    private static final float HIP_HEIGHT = HAND_HEIGHT - 10*Mth.cos(LEAN);
    // Lowest corner of a 12 x 4 leg at pitch a is 12 cos(a) + 2 sin(a).
    private static final float LEG_PITCH = (float)(Math.atan2(2, 12) + Math.acos(HIP_HEIGHT/Math.sqrt(148)));

    private WallPose() {}

    static void apply(AbstractClientPlayer player, PlayerModel<?> m, float phase, float weight, float recovery) {
        float returning = 1 - recovery;
        float dive = ease((phase - 0.17f) / 0.66f) * returning;
        float extend = ease((phase - 0.34f) / 0.49f) * returning;
        float set = ease(phase/0.32f) * returning;
        float own = ease(dive * 2.2f);

        // Foot plane in model pixels, including PlayerRenderer's crouch offset.
        float floor = 16*1.501f - (player.isCrouching() ? 2/0.9375f : 0);
        float leg = LEG_PITCH * dive;
        float hipsY = Mth.lerp(own, m.leftLeg.y, floor - 12*Mth.cos(leg) - 2*Mth.sin(leg));
        float hipsZ = Mth.lerp(own, m.leftLeg.z, 3.15f*dive + 1.05f*set*(1-dive));
        float pitch = Mth.lerp(dive, m.body.xRot, LEAN);
        float neckY = hipsY - 12*Mth.cos(pitch);
        float neckZ = hipsZ - 12*Mth.sin(pitch);
        m.body.y = Mth.lerp(own, m.body.y, neckY);
        m.body.z = Mth.lerp(own, m.body.z, neckZ);
        m.body.xRot = pitch;
        m.body.yRot *= 1 - own;
        m.head.y = Mth.lerp(own, m.head.y, neckY);
        m.head.z = Mth.lerp(own, m.head.z, neckZ);
        m.head.xRot = Mth.lerp(dive, m.head.xRot, 0.58f + 0.13f * (1 - extend));
        m.head.yRot *= 1 - 0.84f*dive;
        m.hat.copyFrom(m.head);

        boolean first = player == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        for (int side = -1; side <= 1; side += 2) {
            ModelPart foot = side > 0 ? m.rightLeg : m.leftLeg;
            foot.y = hipsY;
            foot.z = hipsZ;
            foot.xRot = Mth.lerp(own, foot.xRot, leg);
            Knee knee = Knee.of(foot);
            knee.shinobi$setJoint(knee.shinobi$getFlex() * (1 - own), knee.shinobi$getWaist() * (1 - own));
            foot.yRot = Mth.lerp(own, foot.yRot, -side * 0.185f*dive);
            foot.zRot *= 1 - own;

            ModelPart arm = side > 0 ? m.rightArm : m.leftArm;
            // Seal at the chest, open the hands and put both on the ground
            // before the first wall block appears. Stay clear of the face.
            float start = (first ? -1.87f : -1.42f) + side * 0.075f * (1 - set);
            float armPitch = Mth.lerp(extend, start, -REACH);
            float outward = ease((phase - 0.28f) / 0.45f);
            arm.x = Mth.lerp(own, arm.x, -side * (5 + 0.38f*extend));
            arm.y = Mth.lerp(own, arm.y, neckY + 2*Mth.cos(pitch));
            arm.z = Mth.lerp(own, arm.z, neckZ + 2*Mth.sin(pitch));
            arm.xRot = Mth.lerp(weight, arm.xRot, armPitch);
            arm.yRot = Mth.lerp(weight, arm.yRot, side*Mth.lerp(outward,-0.34f,0.12f));
            arm.zRot = Mth.lerp(weight, arm.zRot, side*0.17f*(1 - set));
        }
        // Vanilla copied the trousers before the sleeve hook.
        m.leftPants.copyFrom(m.leftLeg);
        m.rightPants.copyFrom(m.rightLeg);
    }
}
