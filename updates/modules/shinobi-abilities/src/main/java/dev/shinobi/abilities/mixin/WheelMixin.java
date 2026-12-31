package dev.shinobi.abilities.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.shinobi.abilities.Ability;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import shinobi.jutsu.JutsuWheelScreen;

@Mixin(value = JutsuWheelScreen.class, remap = false)
abstract class WheelMixin {
    @ModifyExpressionValue(method = "drawHub", at = @At(value = "INVOKE",
            target = "Lshinobi/jutsu/Jutsu;chakraCost()I"))
    private int abilities$displayCost(int cost) {
        return Ability.cost(Minecraft.getInstance().player, cost);
    }
}
