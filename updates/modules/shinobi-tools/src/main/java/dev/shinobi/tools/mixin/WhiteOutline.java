package dev.shinobi.tools.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.shinobi.tools.client.RaijinClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
abstract class WhiteOutline {
    // Override the outline pass only. Preserve teams, nameplates and other glows.
    @WrapOperation(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;getTeamColor()I"))
    private int shinobiTools$outlineColor(Entity entity, Operation<Integer> original) {
        return RaijinClient.outlined(entity) ? 0xffffff : original.call(entity);
    }
}
