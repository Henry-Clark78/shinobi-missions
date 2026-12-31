package dev.shinobi.clone.mixin;

import dev.shinobi.abilities.Windup;
import dev.shinobi.abilities.client.CastBar;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = CastBar.class, remap = false)
abstract class SealBar {
    @ModifyConstant(method = "render", constant = @Constant(intValue = 29), allow = 1)
    private static int shadow$raise(int original) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson()) return original;
        var cast = mc.player.getExistingDataOrNull(Windup.ACTIVE);
        return cast != null && !"amaterasu".equals(cast.id()) ? -22 : original;
    }
}
