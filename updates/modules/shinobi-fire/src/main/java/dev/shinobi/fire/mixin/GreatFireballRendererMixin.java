package dev.shinobi.fire.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.shinobi.fire.FlightSegment;
import dev.shinobi.fire.GreatFireball;
import dev.shinobi.fire.client.GreatFlame;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import shinobi.jutsu.FireballEntity;
import shinobi.jutsu.FireballRenderer;

@Mixin(value = FireballRenderer.class, remap = false)
abstract class GreatFireballRendererMixin {
    @Inject(method = "render(Lshinobi/jutsu/FireballEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"))
    private void fire$interpolate(FireballEntity orb, float yaw, float partial, PoseStack pose,
                                  MultiBufferSource source, int light, CallbackInfo ci) {
        var offset = FlightSegment.offset(orb, partial);
        pose.pushPose();
        pose.translate(offset.x, offset.y, offset.z);
    }

    @ModifyExpressionValue(method = "render(Lshinobi/jutsu/FireballEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lshinobi/jutsu/FireballEntity;getBbHeight()F"))
    private float fire$align(float original, FireballEntity orb, float yaw, float partial) {
        return (float) (2 * GreatFireball.lift(GreatFireball.diameter(orb.tickCount - 1 + partial)));
    }

    @Inject(method = "render(Lshinobi/jutsu/FireballEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("RETURN"))
    private void fire$surface(FireballEntity orb, float yaw, float partial, PoseStack pose,
                              MultiBufferSource source, int light, CallbackInfo ci) {
        GreatFlame.draw(orb, partial, pose, source);
        pose.popPose();
    }
}
