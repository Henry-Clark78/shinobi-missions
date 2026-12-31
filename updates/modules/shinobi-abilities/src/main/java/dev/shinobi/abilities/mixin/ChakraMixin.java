package dev.shinobi.abilities.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.shinobi.abilities.Ability;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import shinobi.core.Shinobi;

@Mixin(value = Shinobi.class, remap = false)
abstract class ChakraMixin {
    // Apply after family multipliers so the stored base capacity stays independent.
    @ModifyReturnValue(method = "capacity", at = @At("RETURN"))
    private static int abilities$capacity(int original, ServerPlayer player) {
        long capacity = Math.round(original * Ability.STAMINA.multiplier(player));
        return (int) Math.min(Integer.MAX_VALUE, capacity);
    }
}
