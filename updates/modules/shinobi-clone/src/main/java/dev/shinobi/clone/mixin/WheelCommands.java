package dev.shinobi.clone.mixin;

import dev.shinobi.clone.Rules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import shinobi.jutsu.JutsuCommands;

@Mixin(value = JutsuCommands.class, remap = false)
abstract class WheelCommands {
    @ModifyConstant(method = {"register"},
            constant = @Constant(intValue = 5), require = 1, allow = 1)
    private static int shadow$slots(int old) { return Rules.SLOTS; }
}
