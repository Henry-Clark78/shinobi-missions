package dev.shinobi.tools.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.shinobi.tools.NinjaTools;
import dev.shinobi.tools.ThrownTool;
import dev.shinobi.tools.ToolKind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = NinjaTools.ID, value = Dist.CLIENT)
public final class ToolRenderer extends EntityRenderer<ThrownTool> {
    private final ItemRenderer items;

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(NinjaTools.THROWN_SHURIKEN.get(), ToolRenderer::new);
        event.registerEntityRenderer(NinjaTools.THROWN_KUNAI.get(), ToolRenderer::new);
    }

    private ToolRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownTool tool) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(ThrownTool tool, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        // Arrows spawn at eye level. As in the vanilla thrown-item renderer,
        // keep the newly spawned model out of the thrower's own near plane.
        // Use the interpolated position so sub-tick frames are covered too.
        var camera = entityRenderDispatcher.camera;
        if (camera != null && !camera.isDetached() && camera.getEntity() == tool.getOwner()) {
            double distanceSq = camera.getPosition().distanceToSqr(tool.getPosition(partial));
            if (distanceSq < (tool.tickCount <= 3 ? 4.0 : .36)) return;
        }
        boolean star = tool.kind() == ToolKind.SHURIKEN;
        boolean stuck = tool.embedded();
        // Both item models point along local +Y. Tilt the star slightly to
        // keep its four blades readable from the thrower's viewpoint.
        Vec3 dir = stuck ? tool.entryDirection() : tool.getDeltaMovement();
        float heading = (float)Mth.atan2(dir.x, dir.z);
        float pitch = (float)Mth.atan2(dir.y, dir.horizontalDistance());
        float size = star ? .54f : .77f;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(heading));
        pose.mulPose(Axis.XP.rotation(Mth.HALF_PI - pitch));
        pose.mulPose(Axis.YP.rotationDegrees(star ? -32 : 7));
        if (stuck) {
            // Only bury the tip, with a short damped tremor around the contact point.
            float left = Math.max(0, tool.shakeTime - partial);
            pose.mulPose(Axis.XP.rotationDegrees(.78f * left * Mth.sin(3.3f * left)));
            pose.translate(0, star ? -.126 : -.251, 0);
        } else if (star) {
            pose.mulPose(Axis.ZP.rotationDegrees((tool.tickCount + partial) * 34));
        }
        pose.scale(size, size, size);
        items.renderStatic(tool.getPickupItemStackOrigin(), ItemDisplayContext.NONE,
                light, OverlayTexture.NO_OVERLAY, pose, buffers, tool.level(), tool.getId());
        pose.popPose();
        super.render(tool, yaw, partial, pose, buffers, light);
    }
}
