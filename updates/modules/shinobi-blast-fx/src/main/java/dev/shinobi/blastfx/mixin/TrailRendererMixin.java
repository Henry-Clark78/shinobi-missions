package dev.shinobi.blastfx.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.shinobi.blastfx.BlastFx;
import dev.shinobi.blastfx.client.VortexRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "shinobi.jutsu.FlameTrailRenderer", remap = false)
abstract class TrailRendererMixin {
    @Inject(method = "render(Lshinobi/jutsu/FlameTrail;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), cancellable = true)
    private void blastfx$render(@Coerce Entity trail, float yaw, float partialTick, PoseStack poses,
                                MultiBufferSource buffers, int light, CallbackInfo callback) {
        if (!BlastFx.enabled()) return;
        VortexRenderer.draw(trail, partialTick, poses, buffers);
        callback.cancel();
    }
}
