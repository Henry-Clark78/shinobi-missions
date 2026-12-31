package dev.shinobi.motion;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;

/** Render-only poses, sampled after the locomotion layer on every frame. */
final class SealAnimation {
    private String technique;
    private float duration, onset, time, end, weight, phase, recovery;
    private boolean cancelled;

    void clear() {
        technique = null;
        weight = 0;
    }

    float sprintSuppression() {
        // Carry the existing lean into the dive. Hand seals only partly straighten the back.
        return "earth_wall".equals(technique) ? 0 : SummonContact.ID.equals(technique) ? weight : .72f * weight;
    }

    void begin(String id, int ticks, float partial) {
        clear();
        // EyeStrain drives the whole ocular cast. Do not override either hand,
        // even with empty slots or when the equipment changes during the cast.
        if ("amaterasu".equals(id)) return;
        technique = id;
        duration = ticks;
        onset = partial;
        time = 0;
        cancelled = false;
        end = Float.POSITIVE_INFINITY;
    }

    void finish(AbstractClientPlayer player, float now, boolean released) {
        if (technique == null) return;
        end = Math.max(0, now - onset);
        boolean occupied = !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty();
        cancelled = !released && (occupied || end < duration - 1.25f);
    }

    void sample(float now) {
        if (technique == null) return;
        time = Math.max(0, now - onset);
        float elapsed = cancelled ? Math.min(time, end) : time;
        phase = Math.min(1, elapsed / duration);
        boolean wall = "earth_wall".equals(technique);
        boolean summon = SummonContact.ID.equals(technique);
        float lift = ease(elapsed / (wall ? 2.4f : summon ? 4.3f : 5.9f));
        // Freeze the pose reached on interruption. A committed wall stays
        // grounded through impact, then the legs drive the return to standing.
        float fall = cancelled ? (time - end) / (wall || summon ? 4.2f + 2.8f*phase : 3.6f)
                : summon ? (time - duration - 3f) / 8.4f
                : wall ? (time - duration - 1.65f) / 7.8f : (time - duration - 0.55f) / 5.5f;
        recovery = ease(fall);
        weight = lift * (1 - recovery);
        if (fall >= 1) clear();
    }

    static float ease(float value) {
        float u = Mth.clamp(value, 0, 1);
        return u * u * (3 - 2 * u);
    }

    float kneel() {
        return SummonContact.ID.equals(technique) ? ease((phase-.385f)/.315f)*(1-recovery) : 0;
    }

    boolean active() { return technique != null; }

    boolean apply(AbstractClientPlayer player, PlayerModel<?> model) {
        if (weight <= 0 || player.isUsingItem() || player.isFallFlying()
                || (player.getPose() != Pose.STANDING && player.getPose() != Pose.CROUCHING)) return false;
        if ("earth_wall".equals(technique) && !player.isPassenger()) {
            WallPose.apply(player, model, Mth.clamp((phase-.26f)/.74f,0,1), weight, recovery);
            SharedSeal.apply(player,model,Math.min(.70f, phase*1.82f),weight*(1-ease((phase-.315f)/.32f)));
        } else if (SummonContact.ID.equals(technique) && !player.isPassenger()) {
            KneelPose.apply(player,model,kneel());
            SharedSeal.apply(player,model,Math.min(.70f, phase*1.34f),weight*(1-ease((phase-.41f)/.275f)),
                    .47f*ease((phase-.39f)/.145f));
        } else {
            SharedSeal.apply(player, model, phase, weight);
        }
        return true;
    }
}
