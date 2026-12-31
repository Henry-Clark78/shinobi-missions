package dev.shinobi.amaterasu.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import dev.shinobi.amaterasu.AmaterasuMod;
import dev.shinobi.amaterasu.client.FireSprites;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityFireMixin {
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;displayFireAnimation()Z"))
    private boolean amaterasu$show(boolean vanilla, Entity target) {
        return vanilla || target.hasData(AmaterasuMod.BURN);
    }

    @ModifyExpressionValue(method = "renderFlame", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/model/Material;sprite()Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"))
    private TextureAtlasSprite amaterasu$tint(TextureAtlasSprite sprite, PoseStack pose, MultiBufferSource buffers,
                                              Entity target, Quaternionf camera) {
        if (!target.hasData(AmaterasuMod.BURN)) return sprite;
        return sprite == net.minecraft.client.resources.model.ModelBakery.FIRE_0.sprite()
                ? FireSprites.FIRST.sprite() : FireSprites.SECOND.sprite();
    }
}
