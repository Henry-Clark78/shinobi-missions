package dev.shinobi.clone.client;

import dev.shinobi.clone.Shadow;
import dev.shinobi.motion.Knee;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Items;

final class ShadowModel extends PlayerModel<Shadow> {
    ShadowModel(ModelPart root, boolean slim) { super(root, slim); }

    private static float ease(float f) {
        float t = Mth.clamp(f, 0, 1);
        return t*t*(3-2*t);
    }

    @Override public void setupAnim(Shadow copy, float walk, float amount, float age, float yaw, float pitch) {
        body.z = head.z = 0;
        Knee.of(leftLeg).shinobi$setJoint(0, 0);
        Knee.of(rightLeg).shinobi$setJoint(0, 0);
        attackTime = 0;
        boolean right = copy.getMainArm() == HumanoidArm.RIGHT;
        rightArmPose = !copy.held().isEmpty() && right ? ArmPose.ITEM : ArmPose.EMPTY;
        leftArmPose = !copy.held().isEmpty() && !right ? ArmPose.ITEM : ArmPose.EMPTY;
        super.setupAnim(copy, walk, amount, age, yaw, pitch);
        float partial = Mth.clamp(age - copy.tickCount, 0, 1);
        float running = ease(copy.leaning(partial)) * ease(amount*3.6f);
        if (running > 0) run(walk*.6662f, amount, running);
        float t = copy.elapsed(partial);
        if (copy.action() < 0 && (copy.held().is(Items.BOW) || copy.held().is(Items.CROSSBOW))) {
            if (t >= 0 && t < 15) drawBow(t, right ? 1 : -1);
        } else if (t >= 0 && t < 9 && copy.action() != 0) strike(copy, t, right ? 1 : -1);
        hat.copyFrom(head);
        jacket.copyFrom(body);
        rightSleeve.copyFrom(rightArm);
        leftSleeve.copyFrom(leftArm);
        leftPants.copyFrom(leftLeg);
        rightPants.copyFrom(rightLeg);
    }

    private void run(float phase, float amount, float weight) {
        float cycle = Mth.cos(2 * phase);
        float hip = 12 + weight*amount*(.706f-.33f*cycle);
        body.xRot = (.75f+.008f*cycle)*weight;
        float c = Mth.cos(body.xRot), s = Mth.sin(body.xRot);
        body.y = hip - 12*c;
        body.z = .45f*weight - 12*s;
        head.y = body.y + .7f*weight;
        head.z = body.z - .72f*weight;
        for (int sign = -1; sign <= 1; sign+=2) {
            ModelPart leg = sign > 0 ? rightLeg : leftLeg;
            float u = Stride.phase(phase, sign);
            float thigh = Stride.thigh(u);
            leg.xRot = Mth.lerp(weight,leg.xRot,amount*thigh);
            float flex = weight * amount * (Stride.shin(u)-thigh);
            Knee.of(leg).shinobi$setJoint(flex, Mth.clamp(body.xRot-leg.xRot,0,1.39f)*weight);
            float lower = leg.xRot + flex;
            float bottom = hip+6*(Mth.cos(leg.xRot)+Mth.cos(lower))+2*Math.abs(Mth.sin(lower));
            leg.y = hip - Mth.clamp(bottom-24,0,3*weight);
            leg.z = .45f * weight;
            ModelPart arm = sign > 0 ? rightArm : leftArm;
            arm.y = body.y + 2*c - .36f*weight;
            arm.z = body.z + 2*s + .75f*weight;
            arm.xRot = Mth.lerp(weight, arm.xRot,1.44f-.07f*sign*Mth.cos(phase));
            arm.yRot = Mth.lerp(weight, arm.yRot,-sign*.17f);
            arm.zRot = Mth.lerp(weight, arm.zRot,sign*.115f);
        }
    }

    private void drawBow(float t, int sign) {
        ModelPart front = sign > 0 ? rightArm : leftArm;
        ModelPart back = sign > 0 ? leftArm : rightArm;
        float w = ease(t/4f) * (1 - ease((t-10f)/5f));
        float pull = ease(t/9f);
        float aim = head.xRot - Mth.HALF_PI;
        front.xRot = Mth.lerp(w,front.xRot,aim);
        front.yRot = Mth.lerp(w,front.yRot,head.yRot-sign*.12f);
        back.xRot = Mth.lerp(w,back.xRot,aim + .04f);
        back.yRot = Mth.lerp(w,back.yRot,head.yRot+sign*(.82f-.47f*pull));
        back.z += w*pull*2;
        body.yRot -= sign*w*pull*.2f;
    }

    private void strike(Shadow copy, float t, int sign) {
        boolean bare = copy.held().isEmpty(), throwing = copy.action() < 0;
        if (bare && copy.action()%2 == 0) sign = -sign;
        ModelPart arm = sign > 0 ? rightArm : leftArm;
        ModelPart guard = sign > 0 ? leftArm : rightArm;
        float load = ease(t/1.55f);
        float slash = ease((t-1.45f)/2.1f);
        float w = load*(1-ease((t-3.68f)/5.32f));
        float turn = sign*w*(.34f-.78f*slash);
        body.yRot += turn;
        body.xRot += .16f*w*slash;
        arm.z += sign*5*Mth.sin(turn);
        guard.z -= sign*5*Mth.sin(turn);
        float start = bare ? -.45f : throwing ? -3.02f : -2.66f;
        float stop = bare ? -1.5f : throwing ? -1.24f : -.94f;
        arm.xRot = Mth.lerp(w,arm.xRot,Mth.lerp(slash,start,stop));
        arm.yRot = Mth.lerp(w,arm.yRot,sign*(.34f-.65f*slash));
        arm.zRot = Mth.lerp(w,arm.zRot,sign*(.28f-.46f*slash));
        guard.xRot = Mth.lerp(w,guard.xRot,-1.08f+.8f*slash);
        guard.yRot = Mth.lerp(w,guard.yRot,.32f*sign);
    }
}
