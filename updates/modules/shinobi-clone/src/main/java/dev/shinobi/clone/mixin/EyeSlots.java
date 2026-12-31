package dev.shinobi.clone.mixin;

import dev.shinobi.clone.Rules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Pseudo
@Mixin(targets = "dev.shinobi.amaterasu.client.FlameClient", remap = false)
abstract class EyeSlots {
    @ModifyConstant(method = "overlay", constant = @Constant(intValue = 5, ordinal = 0), allow = 1)
    private static int shadow$eyeSlots(int old) { return Rules.SLOTS; }
}
