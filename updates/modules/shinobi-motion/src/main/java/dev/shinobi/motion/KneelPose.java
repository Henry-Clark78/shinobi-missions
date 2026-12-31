package dev.shinobi.motion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

import static dev.shinobi.motion.SummonContact.*;

/** A planted leading foot, a folded trailing shin and one load-bearing hand. */
final class KneelPose {
    private KneelPose() {}

    static void apply(AbstractClientPlayer p, PlayerModel<?> m, float drop) {
        if (drop <= 0) return;
        int lead = p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        float own = SealAnimation.ease(drop*2.25f);
        float floor = 16*1.501f - (p.isCrouching() ? 2/.9375f : 0);
        float folded = THIGH * drop;
        float lower = Mth.HALF_PI * drop;
        float height = Math.min(12, 6*(Mth.cos(folded) + Mth.cos(lower)) + 2*Mth.sin(lower));
        float front = -(float)Math.acos(Mth.clamp((height - 6)/6, 0, 1));
        float hipY = Mth.lerp(own, m.leftLeg.y, floor-height);
        float hipZ = Mth.lerp(own, m.leftLeg.z, HIP_Z*drop);
        float pitch = Mth.lerp(drop, m.body.xRot, LEAN);
        float y = hipY-12*Mth.cos(pitch), z = hipZ-12*Mth.sin(pitch);
        m.body.y = Mth.lerp(own, m.body.y, y);
        m.body.z = Mth.lerp(own, m.body.z, z);
        float twist = lead*TWIST*drop;
        float tilt = Mth.sin(twist), across = Mth.cos(twist);
        // Rx(pitch) Ry(-twist) expressed in the model's ZYX drawing order.
        m.body.xRot = (float)Math.atan2(Mth.sin(pitch), Mth.cos(pitch)*across);
        m.body.yRot = Mth.lerp(own, m.body.yRot, (float)Math.asin(-Mth.cos(pitch)*tilt));
        m.body.zRot = Mth.lerp(own, m.body.zRot, (float)Math.atan2(-Mth.sin(pitch)*tilt,across));
        m.head.y = Mth.lerp(own, m.head.y, y+.4f*drop);
        m.head.z = Mth.lerp(own, m.head.z, z-.38f*drop);
        m.head.xRot = Mth.lerp(drop, m.head.xRot, .44f);
        m.head.yRot *= 1 - .80f*drop;
        m.hat.copyFrom(m.head);
        boolean first = Minecraft.getInstance().player == p && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        if (first) m.body.z += 10*drop;
        for (int side=-1; side<=1; side+=2) {
            boolean plant = side == lead;
            var leg = side>0 ? m.rightLeg : m.leftLeg;
            float thigh = plant ? folded : front;
            float shin = plant ? lower : 0;
            leg.y = hipY;
            leg.z = hipZ;
            leg.xRot = Mth.lerp(own,leg.xRot,thigh);
            leg.yRot = Mth.lerp(own,leg.yRot,-lead*(plant?.17f:.73f)*drop);
            leg.zRot *= 1-own;
            var knee = Knee.of(leg);
            knee.shinobi$setJoint(Mth.lerp(own,knee.shinobi$getFlex(),shin-thigh),
                    Mth.lerp(own,knee.shinobi$getWaist(),Mth.clamp(pitch-thigh,0,1.34f)));
            var arm = side>0 ? m.rightArm : m.leftArm;
            float x = -side*5*across;
            float sy = y + 2*Mth.cos(pitch) + side*5*tilt*Mth.sin(pitch);
            float sz = z + 2*Mth.sin(pitch) - side*5*tilt*Mth.cos(pitch);
            float angle = plant ? -ARM : 2.17f, turn = plant ? -lead*INWARD : lead*.60f;
            if (first && plant) {
                // Keep the contact point fixed, but bring the shoulder below the camera.
                // First-person Model shifts the entire skin behind the eye by 0.25 blocks.
                float a = 1.04f, b = .49f;
                // In a first-person view the physical shoulder sits in front of the lens
                // when kneeling. Project the sleeve past the near edge without moving the palm.
                int fov = Minecraft.getInstance().options.fov().get();
                float extra = .75f + .008f*Math.max(0, fov-72);
                float scale = 1 + extra*SealAnimation.ease((drop-.30f)/.6f);
                arm.yScale = scale;
                float tip = 10*scale*Mth.sin(a) + 2*Mth.cos(a);
                float offset = p.isCrouching() ? .27f : .25f;
                x = -lead*((float)ACROSS*16/.9375f + tip*Mth.sin(b) - Mth.cos(b));
                sy = floor-10*scale*Mth.cos(a)-2*Mth.sin(a);
                sz = -((float)FORWARD+offset)*16/.9375f + tip*Mth.cos(b) + Mth.sin(b);
                angle = -a;
                turn = -lead*b;
            } else if (first) {
                sz += 12*drop;
            }
            arm.x = Mth.lerp(own,arm.x,x);
            arm.y = Mth.lerp(own,arm.y,sy);
            arm.z = Mth.lerp(own,arm.z,sz);
            arm.xRot = Mth.lerp(drop,arm.xRot,angle);
            arm.yRot = Mth.lerp(drop,arm.yRot,turn);
            arm.zRot = Mth.lerp(drop,arm.zRot,plant ? 0 : -lead*.12f);
        }
        m.leftPants.copyFrom(m.leftLeg);
        m.rightPants.copyFrom(m.rightLeg);
    }
}
