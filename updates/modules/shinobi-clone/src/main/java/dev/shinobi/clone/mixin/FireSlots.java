package dev.shinobi.clone.mixin;

import dev.shinobi.clone.Rules;
import dev.shinobi.fire.client.FireClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = FireClient.class, remap = false)
abstract class FireSlots {
    @ModifyConstant(method = "hud", constant = @Constant(intValue = 5), allow = 1)
    private static int shadow$fireSlots(int old) { return Rules.SLOTS; }
}
