package dev.shinobi.fire.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.shinobi.fire.FireStyle;
import dev.shinobi.fire.PhoenixSpark;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Pixel flame with a bright round leading edge and short crossed wakes. */
final class PhoenixRenderer extends EntityRenderer<PhoenixSpark> {
    static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(
            FireStyle.ID, "textures/entity/embers.png");

    PhoenixRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(PhoenixSpark spark) { return SHEET; }

    // Network corrections can arrive between the entity tick and the next
    // rendered frame. Both the head and the trail use one continuous path.
    @Override
    public Vec3 getRenderOffset(PhoenixSpark spark, float partial) {
        Vec3 shown = new Vec3(Mth.lerp(partial, spark.xOld, spark.getX()),
                Mth.lerp(partial, spark.yOld, spark.getY()), Mth.lerp(partial, spark.zOld, spark.getZ()));
        return spark.at(spark.distance(partial)).subtract(shown);
    }

    @Override
    public void render(PhoenixSpark spark, float yaw, float partial, PoseStack pose,
                       MultiBufferSource source, int light) {
        var camera = entityRenderDispatcher.camera;
        boolean self = !camera.isDetached() && camera.getEntity() == spark.getOwner();
        float z = (float) spark.distance(partial);
        float visibility = self ? Mth.clamp((z-1.3f)/1.65f, 0, 1) : Mth.clamp((z-.14f)*2, 0, 1);
        if (visibility <= 0) return;
        float age = spark.tickCount + partial + spark.getId()*0.37f;
        int frame = Mth.floor(age*1.25f)&7;
        float size = PhoenixSpark.SIZE * (.92f + .08f*Mth.sin(age*1.76f)) * visibility;
        float wake = Math.min(Math.max(z-(self ? 1.15f : .33f), 0), 1.57f + .16f*Mth.sin(age));
        VertexConsumer draw = source.getBuffer(RenderType.entityTranslucentEmissive(SHEET));

        // Face the core toward the viewer. Align the tail in world space with the previous path.
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        Matrix4f view = pose.last().pose();
        plane(draw, view, -.98f*size, -.98f*size, .98f*size, .98f*size, 0,
                64, 16*frame, 16, 16, 0xCCFFFFFF);
        float radius = size/2;
        plane(draw, view, -radius, -radius, radius, radius, .01f, 48, 16*frame, 16, 16, -1);
        pose.popPose();
        if (wake <= .06f) return;
        Vec3 tail = spark.at(z-wake).subtract(spark.at(z));
        // Seen along the flight line the three quads would overlap as spokes.
        // Taper them away when foreshortened, keeping the bright head readable.
        double alignment = Math.abs(tail.normalize().dot(camera.getPosition().subtract(spark.at(z)).normalize()));
        float side = (float) Mth.clamp((1 - alignment) / .085, 0, 1);
        if (side < .025f) return;
        float angle = (float) Mth.atan2(-tail.z, tail.x);
        float vertical = (float) Mth.atan2(tail.y, tail.horizontalDistance());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotation(angle));
        pose.mulPose(Axis.ZP.rotation(vertical));
        pose.mulPose(Axis.XP.rotation(age*.115f));
        float length = (float)tail.length();
        float h = size * .53f * side;
        for (int i=0;i<3;i++) {
            plane(draw, pose.last().pose(), 0, -h, length, h, 0, 0, ((frame+3*i)&7)*16, 48, 16, 0xDAFFFFFF);
            pose.mulPose(Axis.XP.rotationDegrees(60));
        }
        // A few broken, block-sized flecks keep the contour from becoming a solid beam.
        for (int i=0; i<4; i++) {
            float seed = Mth.frac(i*.631f + age*.185f);
            float along = length*(.37f+.62f*seed);
            float spread = h*(.68f + seed*.52f);
            float r = (.015f+.038f*(1-seed))*visibility;
            int rgb = i%2 == 0 ? 0xFFFFC337 : 0xFFF85C0C;
            plane(draw, pose.last().pose(), along-r, spread-r, along+r, spread+r, 0,
                    126,126,1,1,rgb);
            pose.mulPose(Axis.XP.rotationDegrees(137));
        }
        pose.popPose();
    }

    static void plane(VertexConsumer out, Matrix4f m, float x0, float y0, float x1, float y1,
                              float z, int u, int v, int w, int h, int rgba) {
        float a = (u+.45f)/128, b = (v+.45f)/128, c = (u+w-.45f)/128, d = (v+h-.45f)/128;
        vertex(out,m,x0,y0,z,a,d,rgba);
        vertex(out,m,x1,y0,z,c,d,rgba);
        vertex(out,m,x1,y1,z,c,b,rgba);
        vertex(out,m,x0,y1,z,a,b,rgba);
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float x,float y,float z,float u,float v,int rgba) {
        out.addVertex(m,x,y,z).setColor(rgba).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0,1,0);
    }
}
