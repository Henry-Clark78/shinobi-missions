package dev.shinobi.motion.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.shinobi.motion.Knee;
import dev.shinobi.motion.LegMesh;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelPart.class)
abstract class KneeMixin implements Knee {
    @Shadow @Final private List<ModelPart.Cube> cubes;
    @Unique private float motion$flex, motion$waist;
    @Unique private LegMesh motion$mesh;

    @Override public float shinobi$getFlex() { return motion$flex; }
    @Override public float shinobi$getWaist() { return motion$waist; }
    @Override public void shinobi$setJoint(float flex, float waist) {
        motion$flex = flex;
        motion$waist = waist;
    }

    // Pants, leggings and boots receive the same pose through vanilla's copy.
    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void motion$copyKnee(ModelPart source, CallbackInfo ci) {
        Knee joint = Knee.of(source);
        shinobi$setJoint(joint.shinobi$getFlex(), joint.shinobi$getWaist());
    }

    @Inject(method = "loadPose", at = @At("HEAD"))
    private void motion$clearKnee(PartPose pose, CallbackInfo ci) {
        shinobi$setJoint(0, 0);
    }

    @Inject(method = "compile", at = @At("HEAD"), cancellable = true)
    private void motion$drawKnee(PoseStack.Pose pose, VertexConsumer out, int light, int overlay,
                                 int color, CallbackInfo ci) {
        if (motion$flex <= 0.0001f || cubes.size() != 1) return;
        ModelPart.Cube box = cubes.getFirst();
        if (motion$mesh == null || motion$mesh.box != box) motion$mesh = new LegMesh(box, out);
        if (motion$mesh.render(pose, out, light, overlay, color, motion$flex, motion$waist)) ci.cancel();
    }
}
