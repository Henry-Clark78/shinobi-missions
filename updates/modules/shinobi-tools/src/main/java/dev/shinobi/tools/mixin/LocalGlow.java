package dev.shinobi.tools.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.shinobi.tools.client.RaijinClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
abstract class LocalGlow {
    @ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
    private boolean shinobiTools$glowing(boolean vanilla, Entity entity) {
        return vanilla || RaijinClient.outlined(entity);
    }
}
