package dev.shinobi.motion;

import dev.shinobi.abilities.Windup;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import static dev.shinobi.motion.SealAnimation.ease;

/** Add the hips, spine and stride to NEA's sprint. All units are vanilla model pixels or radians. */
final class SprintPose {
    private static final Map<AbstractClientPlayer, SprintPose> RUNNERS = new WeakHashMap<>();
    private static final float LEAN = 43 * Mth.DEG_TO_RAD;
    private static final float TRAIL = 83 * Mth.DEG_TO_RAD;
    private static final float CROUCH_DROP = 2 / 0.9375f;
    static volatile boolean enabled;

    // Tick the blend once per simulation step, independently of how many times the model is rendered.
    private float lastRun, run, lastAir, air;
    private float lastFree = 1, free = 1;
    private boolean fromCrouch;

    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer p)) return;
        boolean sprint = enabled && p.isSprinting() && canBlend(p) && p.getPose() == Pose.STANDING && !p.isUsingItem()
                && p.walkAnimation.speed() > 0.06f;
        SprintPose state = RUNNERS.get(p);
        if (!sprint && (state == null || state.run <= 0)) {
            if (state != null) RUNNERS.remove(p);
            return;
        }
        if (state == null) {
            state = new SprintPose();
            RUNNERS.put(p, state);
        }
        state.lastRun = state.run;
        state.lastAir = state.air;
        state.lastFree = state.free;
        state.fromCrouch = p.getPose() == Pose.CROUCHING || p.isCrouching()
                || (sprint && state.fromCrouch && state.run < 1);
        // Releasing W when planting the hands must not pull the torso upright mid-dive.
        Windup cast = p.getExistingDataOrNull(Windup.ACTIVE);
        boolean planting = cast != null && "earth_wall".equals(cast.id());
        if (sprint || !planting) state.run = Mth.clamp(state.run + (sprint ? 0.205f : -0.24f), 0, 1);
        state.free = p.swinging || p.isUsingItem() ? 0 : Math.min(1, state.free + 0.30f);
        state.air = Mth.clamp(state.air + (p.onGround() ? -0.34f : 0.29f), 0, 1);
    }

    private static boolean canBlend(AbstractClientPlayer p) {
        return p.isAlive() && !p.isSpectator() && (p.getPose() == Pose.STANDING || p.getPose() == Pose.CROUCHING)
                && !p.isPassenger() && !p.getAbilities().flying && !p.isInWaterOrBubble()
                && !p.isInLava() && !p.onClimbable() && !p.isAutoSpinAttack();
    }

    static boolean apply(AbstractClientPlayer p, PlayerModel<?> m, float walk, float amount, float sealing) {
        SprintPose state = RUNNERS.get(p);
        if (state == null || !enabled || !canBlend(p)) return false;
        Minecraft mc = Minecraft.getInstance();
        float partial = mc.getTimer().getGameTimeDeltaPartialTick(false);
        float running = ease(Mth.lerp(partial, state.lastRun, state.run));
        float air = ease(Mth.lerp(partial, state.lastAir, state.air));
        float weight = running * (1 - sealing);
        float trail = weight * ease(Mth.lerp(partial, state.lastFree, state.free));
        if (weight <= 0) return false;

        // Use the same distance clock as the walk we blend into, so a foot never swaps sides on release.
        float phase = 0.6662f * walk;
        float stride = Mth.cos(phase);
        float passing = Mth.sin(phase);
        float cycle = (2 * stride * stride - 1) * (1 - air);
        float turning = 0.033f * passing * weight;
        boolean first = p == mc.player && mc.options.getCameraType().isFirstPerson();
        // In first-person the camera remains at its normal eye position. Keep
        // the forward-leaning chest behind the reticle even when looking down.
        float hipZ = (first ? 6.35f : 0.45f) + 0.06f * cycle;
        float hipY = 12 + amount * (0.706f - 0.33f * cycle);
        float angle = LEAN + 0.008f * cycle - 0.07f * air;

        // Blend in world-relative model coordinates. Vanilla changes its pose
        // and its two-pixel render offset on different ticks when sneaking.
        boolean sneak = state.fromCrouch;
        float offset = p.isCrouching() ? CROUCH_DROP : 0;
        float start = sneak ? 0.5f : 0;
        float pitch = Mth.lerp(weight, start, angle);
        float sin = Mth.sin(pitch), cos = Mth.cos(pitch);
        float baseY = (sneak ? 3.2f + CROUCH_DROP : 0) + 12 * Mth.cos(start);
        float baseZ = 12 * Mth.sin(start);
        // The shirt rotates around the neck. Solve the pivot from the hips.
        float neckY = Mth.lerp(weight, baseY, hipY) - 12 * cos - offset;
        float neckZ = Mth.lerp(weight, baseZ, hipZ) - 12 * sin;
        m.body.xRot = pitch;
        m.body.yRot += turning;
        m.body.y = neckY;
        m.body.z = neckZ;
        m.head.y = neckY + Mth.lerp(weight, sneak ? 1 : 0, 0.70f);
        m.head.z = neckZ - 0.72f * weight;
        m.head.xRot += weight * (0.031f + 0.005f * cycle);
        m.hat.copyFrom(m.head);

        // Draw the shoulders back slightly so the square sleeves clear the waist.
        float armY = neckY + 2 * cos + Mth.lerp(weight, 2 - 2 * Mth.cos(start), -0.36f);
        float armZ = neckZ + 2 * sin + Mth.lerp(weight, -2 * Mth.sin(start), 0.75f);
        float legY = Mth.lerp(weight, sneak ? 12.2f + CROUCH_DROP : 12, hipY) - offset;
        float legZ = Mth.lerp(weight, sneak ? 4 : 0, hipZ);
        for (int side = -1; side <= 1; side += 2) {
            ModelPart foot = side > 0 ? m.rightLeg : m.leftLeg;
            float travel = side * stride;
            float t = Stride.phase(phase, side);
            float thigh = Mth.lerp(air, Stride.thigh(t), side > 0 ? 0.57f : -0.73f);
            float shin = Mth.lerp(air, Stride.shin(t), side > 0 ? 1.45f : 0.22f);
            foot.xRot = Mth.lerp(weight, foot.xRot, amount * thigh);
            float flex = weight * amount * (shin - thigh);
            float waist = Mth.clamp(pitch - foot.xRot, 0, 1.39f) * weight;
            Knee.of(foot).shinobi$setJoint(flex, waist);
            foot.y = legY;
            if (!sneak && p.onGround()) {
                // Blending rotations does not interpolate the sole in a straight
                // line. Tuck the thigh into the hip when its toe would go below
                // the floor, without moving the player's head or camera.
                float lower = foot.xRot + flex;
                float sole = legY + 6 * (Mth.cos(foot.xRot) + Mth.cos(lower)) + 2 * Math.abs(Mth.sin(lower));
                foot.y -= Mth.clamp(sole - 16 * 1.501f, 0, 3 * weight);
            }
            foot.z = legZ;

            ModelPart arm = side > 0 ? m.rightArm : m.leftArm;
            arm.y = armY;
            arm.z += armZ + side * 5 * Mth.sin(turning);
            if (trail > 0) {
                arm.xRot = Mth.lerp(trail, arm.xRot, TRAIL - 0.069f * travel * (1 - air) + 0.015f * cycle);
                arm.yRot = Mth.lerp(trail, arm.yRot, -side * (0.17f + 0.15f * air));
                arm.zRot = Mth.lerp(trail, arm.zRot, side * 0.115f);
            }
        }
        m.leftPants.copyFrom(m.leftLeg);
        m.rightPants.copyFrom(m.rightLeg);
        return true;
    }
}
