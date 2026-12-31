package dev.shinobi.fire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.shinobi.fire.FireStyle;
import dev.shinobi.fire.GreatFireball;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import shinobi.jutsu.FireballEntity;

import static dev.shinobi.fire.client.PhoenixRenderer.plane;

/** A hot pixel surface over the upstream rotating layers. The wake stays in world space. */
public final class GreatFlame {
    private static final ResourceLocation INFERNO = ResourceLocation.fromNamespaceAndPath(
            FireStyle.ID, "textures/entity/inferno.png");

    private GreatFlame() {}

    public static void draw(FireballEntity ball, float partial, PoseStack pose, MultiBufferSource source) {
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        float age = Math.max(0, ball.tickCount - 1 + partial);
        float d = GreatFireball.diameter(age);
        int f = Mth.floor(age * 1.2f) & 15;
        pose.pushPose();
        pose.translate(0, GreatFireball.lift(d), 0);
        pose.pushPose();
        pose.mulPose(dispatcher.cameraOrientation());
        // The 26px core matches the physical sphere. Three pixels on either side are heat shimmer.
        float half = d * 16f / 26f;
        plane(source.getBuffer(RenderType.entityTranslucentEmissive(INFERNO)), pose.last().pose(),
                -half, -half, half, half, .025f, (f%4)*32, (f/4)*32, 32, 32, 0xFFFFFFFF);
        pose.popPose();

        var back = ball.getDeltaMovement().normalize().reverse();
        var eye = dispatcher.camera.getPosition().subtract(ball.getPosition(partial).add(0, GreatFireball.lift(d), 0));
        double alignment = Math.abs(eye.normalize().dot(back));
        float length = Math.min(d * 1.18f, age * .88f);
        if (alignment < .96 && length > d * .48f) {
            float width = d * .47f * (float)Mth.clamp((1 - alignment) / .32, 0, 1);
            pose.mulPose(Axis.YP.rotation((float)Mth.atan2(-back.z, back.x)));
            pose.mulPose(Axis.ZP.rotation((float)Mth.atan2(back.y, back.horizontalDistance())));
            pose.mulPose(Axis.XP.rotation(age * .074f));
            var tail = source.getBuffer(RenderType.entityTranslucentEmissive(PhoenixRenderer.SHEET));
            for (int i = 0; i < 3; i++) {
                float end = length * (.95f + .08f * Mth.sin(age * .88f + 2*i));
                plane(tail, pose.last().pose(), d*.15f, -width, end, width, 0, 0,
                        ((f + i*3) & 7)*16, 48, 16, 0xC0FFFFFF);
                pose.mulPose(Axis.XP.rotationDegrees(60));
            }
        }
        pose.popPose();
    }
}
