package dev.shinobi.motion.mixin;

import dev.shinobi.motion.ShinobiMotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Follow the optional animation's own toggle at startup and after an in-game settings refresh. */
@Pseudo
@Mixin(targets = "dev.tr7zw.notenoughanimations.animations.hands.NarutoRunningAnimation", remap = false)
abstract class RunningOptionMixin {
    @Inject(method = "isEnabled()Z", at = @At("RETURN"), require = 0)
    private void motion$runningOption(CallbackInfoReturnable<Boolean> result) {
        ShinobiMotion.setRunningEnabled(result.getReturnValueZ());
    }
}
