package dev.shinobi.clone.mixin;

import dev.shinobi.clone.Rules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import shinobi.jutsu.JutsuNetwork;

@Mixin(value = JutsuNetwork.class, remap = false)
abstract class WheelNetwork {
    @ModifyConstant(method = {"sync", "lambda$static$0", "lambda$static$1"},
            constant = @Constant(intValue = 5), require = 8, allow = 8)
    private static int shadow$slots(int old) { return Rules.SLOTS; }
}
