package dev.shinobi.motion.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.shinobi.motion.ShinobiMotion;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
abstract class SummonFacing {
    // Vanilla lets the head turn independently of the body. Turn the shoulders
    // toward the cast direction during the drop so the palm meets the server's seal.
    @ModifyExpressionValue(method="render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at=@At(value="INVOKE",target="Lnet/minecraft/util/Mth;rotLerp(FFF)F",ordinal=0))
    private float motion$face(float body, LivingEntity entity, float yaw, float partial,
                              PoseStack poses, MultiBufferSource buffer, int light) {
        if (!(entity instanceof AbstractClientPlayer player)) return body;
        float blend = ShinobiMotion.kneeling(player);
        if (blend <= 0) return body;
        return Mth.rotLerp(blend,body,Mth.rotLerp(partial,player.yHeadRotO,player.yHeadRot));
    }
}
