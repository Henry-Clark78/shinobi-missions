package dev.shinobi.amaterasu.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.shinobi.amaterasu.client.FireSprites;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.shinobi.amaterasu.AmaterasuMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ScreenEffectRenderer.class)
abstract class ScreenFireMixin {
    @ModifyExpressionValue(method = "renderScreenEffect", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isOnFire()Z"))
    private static boolean amaterasu$show(boolean vanilla, Minecraft game) {
        return vanilla || game.player.hasData(AmaterasuMod.BURN);
    }

    @ModifyExpressionValue(method = "renderFire", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/model/Material;sprite()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
    private static TextureAtlasSprite amaterasu$sprite(TextureAtlasSprite sprite, Minecraft game) {
        return game.player.hasData(AmaterasuMod.BURN) ? FireSprites.SECOND.sprite() : sprite;
    }

    @WrapOperation(method = "renderScreenEffect", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;renderFire(Lnet/minecraft/client/Minecraft;Lcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private static void amaterasu$tint(Minecraft game, PoseStack poses, Operation<Void> render) {
        if (!game.player.hasData(AmaterasuMod.BURN)) {
            render.call(game, poses);
            return;
        }
        float[] color = RenderSystem.getShaderColor().clone();
        try {
            RenderSystem.setShaderColor(1, 1, 1, 0.55f);
            render.call(game, poses);
        } finally {
            RenderSystem.setShaderColor(color[0], color[1], color[2], color[3]);
        }
    }
}
