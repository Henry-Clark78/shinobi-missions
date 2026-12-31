package dev.shinobi.clone.mixin;

import dev.shinobi.clone.EchoTool;
import dev.shinobi.clone.Shadow;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
abstract class EchoGuard {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void shadow$expire(CallbackInfo ci) {
        var shot = (AbstractArrow)(Object)this;
        if (!shot.level().isClientSide && EchoTool.projected(shot)
                && (shot.tickCount > 44 || !(shot.getOwner() instanceof Shadow copy) || !copy.isAlive())) {
            shot.discard();
            ci.cancel();
        }
    }
}
