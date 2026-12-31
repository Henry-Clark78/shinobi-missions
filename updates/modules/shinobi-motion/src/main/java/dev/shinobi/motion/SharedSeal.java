package dev.shinobi.motion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import static dev.shinobi.motion.SealAnimation.ease;

/** A common two-cuboid silhouette, followed by a technique-specific release. */
final class SharedSeal {
    private SharedSeal() {}

    static void apply(AbstractClientPlayer player, PlayerModel<?> model, float phase, float weight) {
        apply(player,model,phase,weight,0);
    }

    static void apply(AbstractClientPlayer player, PlayerModel<?> model, float phase, float weight, float open) {
        if (weight <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        boolean first = player == mc.player && mc.options.getCameraType().isFirstPerson();
        float meet = ease((phase - .11f)/.31f);
        float release = ease((phase - .81f)/.19f);
        float press = Mth.sin(Mth.PI * ease((phase-.38f)/.43f));
        float aim = first ? Mth.clamp(model.head.xRot, -Mth.HALF_PI, Mth.HALF_PI)
                : Mth.clamp(player.getXRot()*Mth.DEG_TO_RAD, -.75f, .8f);
        float turn = model.head.yRot;
        model.body.xRot += weight * (.095f * meet - .07f * release);
        model.head.xRot += weight * (.094f * meet - .136f * release);
        model.hat.copyFrom(model.head);
        for (int side = -1; side <= 1; side+=2) {
            var arm = side > 0 ? model.rightArm : model.leftArm;
            if (first) {
                // Place both skin cuboids in front of the eyes even when aiming up or down.
                float fall = Math.max(open,1 - meet*(1-release));
                float x = -side * (9.04f + 4.55f*fall);
                float y = 4.31f + 3.75f*fall - .20f*press;
                float z = -13.05f + 3.7f*fall;
                Vector3f pivot = SealArms.pivot(x,y,z,aim,turn,player.isCrouching());
                float sleeve = SealArms.fitSleeve(pivot,side,fall,aim,turn,mc.options.fov().get());
                arm.yScale = Mth.lerp(weight,arm.yScale,sleeve);
                arm.x = Mth.lerp(weight,arm.x,pivot.x);
                arm.y = Mth.lerp(weight,arm.y,pivot.y);
                arm.z = Mth.lerp(weight,arm.z,pivot.z);
                Vector3f angles = SealArms.orientation(arm.xRot,arm.yRot,arm.zRot,side,fall,aim,turn,weight);
                arm.setRotation(angles.x, angles.y, angles.z);
            } else {
                // Both inner edges meet in front of the chest. No fingers or extra mesh.
                float pitch = -.97f - .56f*meet - .047f*press + aim*.40f + .18f*release;
                float inward = .057f + .285f*meet - .62f*release;
                arm.xRot = Mth.lerp(weight, arm.xRot, pitch);
                arm.yRot = Mth.lerp(weight, arm.yRot, -side*inward);
                arm.zRot = Mth.lerp(weight, arm.zRot, side*(.21f*(1-meet) + .18f*release));
            }
        }
    }
}
