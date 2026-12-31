package dev.shinobi.clone.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.shinobi.clone.Shadow;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.PlayerModelPart;

final class ShadowRenderer extends MobRenderer<Shadow, ShadowModel> {
    private final ShadowModel wide, slim;

    ShadowRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ShadowModel(ctx.bakeLayer(ModelLayers.PLAYER), false), .5f);
        wide = model;
        slim = new ShadowModel(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new HumanoidArmorLayer<>(this, new HumanoidArmorModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidArmorModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), ctx.getModelManager()));
        addLayer(new ItemInHandLayer<>(this, ctx.getItemInHandRenderer()));
        addLayer(new CustomHeadLayer<>(this,ctx.getModelSet(),ctx.getItemInHandRenderer()));
        addLayer(new ElytraLayer<>(this,ctx.getModelSet()));
    }

    private static PlayerSkin skin(Shadow e) {
        return e.caster() instanceof AbstractClientPlayer p ? p.getSkin() : DefaultPlayerSkin.get(e.getUUID());
    }

    @Override public ResourceLocation getTextureLocation(Shadow e) { return skin(e).texture(); }
    @Override protected void scale(Shadow e, PoseStack poses, float partial) { poses.scale(.9375f,.9375f,.9375f); }

    @Override public void render(Shadow e, float yaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        model = skin(e).model() == PlayerSkin.Model.SLIM ? slim : wide;
        var p = e.caster();
        model.hat.visible = p == null || p.isModelPartShown(PlayerModelPart.HAT);
        model.jacket.visible = p == null || p.isModelPartShown(PlayerModelPart.JACKET);
        model.leftSleeve.visible = p == null || p.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
        model.rightSleeve.visible = p == null || p.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
        model.leftPants.visible = p == null || p.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
        model.rightPants.visible = p == null || p.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
        super.render(e,yaw,partial,pose,buffer,light);
    }
}
