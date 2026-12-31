package dev.shinobi.amaterasu.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.shinobi.abilities.Windup;
import dev.shinobi.amaterasu.AmaterasuMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Only present with the optional Shinobi Abilities HUD. Keep its server-side
// seal reduction independent of the extra time added to the pending cast.
@Pseudo
@Mixin(targets = "dev.shinobi.abilities.client.CastBar", remap = false)
abstract class CastBarMixin {
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE",
            target = "Ldev/shinobi/abilities/Windup;duration()I"))
    private static int amaterasu$barTicks(int base, @Local Windup cast) {
        return AmaterasuMod.windupTicks(cast.id(), base);
    }
}
