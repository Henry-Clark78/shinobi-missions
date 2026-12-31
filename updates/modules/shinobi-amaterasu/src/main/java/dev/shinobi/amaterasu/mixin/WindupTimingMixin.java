package dev.shinobi.amaterasu.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.shinobi.amaterasu.AmaterasuMod;
import org.spongepowered.asm.mixin.Mixin;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.injection.At;
import shinobi.jutsu.Jutsu;
import shinobi.jutsu.JutsuService;

@Mixin(value = JutsuService.class, remap = false)
abstract class WindupTimingMixin {
    // Jutsu 0.1.0 uses a separate literal for the pending count and the elapsed time.
    @ModifyExpressionValue(method = "requestCast", at = @At(value = "CONSTANT", args = "intValue=10"))
    private static int amaterasu$pendingTicks(int base, @Local String id) {
        return AmaterasuMod.windupTicks(id, base);
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "CONSTANT", args = "intValue=10"))
    private static int amaterasu$elapsedBase(int base, @Local Jutsu technique) {
        return AmaterasuMod.windupTicks(technique.id(), base);
    }
}
