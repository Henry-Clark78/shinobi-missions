package dev.shinobi.motion.mixin;

import dev.shinobi.motion.Knee;
import dev.shinobi.motion.ShinobiMotion;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerPoseMixin {
    @Unique private boolean motion$restore;
    @Unique private float motion$bodyZ, motion$headZ, motion$roll, motion$leftArm, motion$rightArm;

    // HumanoidModel resets limb pivots, but keeps the body's and head's depth.
    // Restore them before this shared model is used for any player again.
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void motion$reset(LivingEntity entity, float walk, float amount, float age,
                              float yaw, float pitch, CallbackInfo ci) {
        if (!motion$restore) return;
        PlayerModel<?> model = (PlayerModel<?>)(Object)this;
        Knee.of(model.leftLeg).shinobi$setJoint(0, 0);
        Knee.of(model.rightLeg).shinobi$setJoint(0, 0);
        model.body.z = motion$bodyZ;
        model.body.zRot = motion$roll;
        model.leftArm.yScale = motion$leftArm;
        model.rightArm.yScale = motion$rightArm;
        model.head.z = motion$headZ;
        motion$restore = false;
    }

    // After NEA resolves movement, immediately before vanilla copies the sleeves
    // and jacket. The seal is sampled once per frame, without a second low-pass.
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
            at = @At(value = "INVOKE", ordinal = 2,
                    target = "Lnet/minecraft/client/model/geom/ModelPart;copyFrom(Lnet/minecraft/client/model/geom/ModelPart;)V"))
    private void motion$overlay(LivingEntity entity, float walk, float amount, float age,
                                float yaw, float pitch, CallbackInfo ci) {
        if (entity instanceof AbstractClientPlayer player) {
            PlayerModel<?> model = (PlayerModel<?>)(Object)this;
            motion$bodyZ = model.body.z;
            motion$roll = model.body.zRot;
            motion$leftArm = model.leftArm.yScale;
            motion$rightArm = model.rightArm.yScale;
            motion$headZ = model.head.z;
            motion$restore = ShinobiMotion.pose(player, model, walk, amount, age);
        }
    }
}
