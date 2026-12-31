package dev.shinobi.clone.mixin;

import dev.shinobi.clone.Rules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import shinobi.jutsu.JutsuHud;

@Mixin(value = JutsuHud.class, remap = false)
abstract class HudSlots {
    @ModifyConstant(method = {"findSlot"},
            constant = @Constant(intValue = 5), require = 1, allow = 1)
    private static int shadow$slots(int old) { return Rules.SLOTS; }
}
