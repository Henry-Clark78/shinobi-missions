package dev.shinobi.clone.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.shinobi.clone.ShinobiClone;
import dev.shinobi.clone.SummoningMark;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import static dev.shinobi.clone.SummoningMark.*;

/** Clip the ink to actual coplanar top faces instead of projecting it across gaps. */
final class SigilRenderer extends EntityRenderer<SummoningMark> {
    private static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(
            ShinobiClone.ID, "textures/entity/summoning_mark.png");
    private static final float R = SIZE/2;

    SigilRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public ResourceLocation getTextureLocation(SummoningMark entity) { return SHEET; }

    @Override public void render(SummoningMark seal, float yaw, float partial, PoseStack stack,
                                 MultiBufferSource source, int light) {
        float age = seal.tickCount + partial;
        int frame = Math.clamp((int)(age*16/DRAW),0,15);
        float fade = Mth.clamp((DRAW+HOLD+FADE-age)/FADE,0,1);
        if (fade <= 0) return;
        var sink = source.getBuffer(RenderType.entityTranslucent(SHEET));
        var ink = new Ink(sink,stack.last().pose(),frame%4,frame/4,(int)(245*fade),light);
        double x = Mth.lerp(partial,seal.xOld,seal.getX());
        double y = Mth.lerp(partial,seal.yOld,seal.getY());
        double z = Mth.lerp(partial,seal.zOld,seal.getZ());
        var level = seal.level();
        var pos = new BlockPos.MutableBlockPos();
        for (int i=Mth.floor(x-R); i<=Mth.floor(x+R); i++) {
            for (int j=Mth.floor(z-R); j<=Mth.floor(z+R); j++) {
                pos.set(i,Mth.floor(y-.01),j);
                var block = level.getBlockState(pos);
                if (block.isAir() || !level.getFluidState(pos.above()).isEmpty()) continue;
                double dx = i-x, dz = j-z, dy = pos.getY()-y;
                block.getCollisionShape(level,pos).forAllBoxes((a,b,c,d,e,f) -> {
                    if (Math.abs(dy+e) > .012) return;
                    float x0 = (float)Math.max(-R,dx+a), z0 = (float)Math.max(-R,dz+c);
                    float x1 = (float)Math.min(R,dx+d), z1 = (float)Math.min(R,dz+f);
                    if (x1 <= x0 || z1 <= z0) return;
                    ink.point(x0,z0);
                    ink.point(x0,z1);
                    ink.point(x1,z1);
                    ink.point(x1,z0);
                });
            }
        }
    }

    private record Ink(VertexConsumer sink, Matrix4f pose, int u, int v, int alpha, int light) {
        void point(float x,float z) {
            sink.addVertex(pose,x,.012f,z).setColor(255,255,255,alpha)
                    .setUv((u+.5f+x/SIZE)/4,(v+.5f+z/SIZE)/4)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0,1,0);
        }
    }
}
