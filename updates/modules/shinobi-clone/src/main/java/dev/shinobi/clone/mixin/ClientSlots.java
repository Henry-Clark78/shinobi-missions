package dev.shinobi.clone.mixin;

import dev.shinobi.clone.Rules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import shinobi.jutsu.ClientJutsu;

@Mixin(value = ClientJutsu.class, remap = false)
abstract class ClientSlots {
    @ModifyConstant(method = {"<clinit>", "receive", "reset"},
            constant = @Constant(intValue = 5), require = 6, allow = 6)
    private static int shadow$slots(int old) { return Rules.SLOTS; }
}
