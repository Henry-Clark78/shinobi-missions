package dev.shinobi.motion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Vector3f;

/**
 * A normal 4 x 12 x 4 leg, split into two blocks at row six. Sample the
 * baked box once so mirrored UVs, skin layers and armor inflation survive.
 * No new texture, render pass, inner cap or hidden second player model.
 */
public final class LegMesh {
    private static final float JOINT = 6f / 16;
    public final ModelPart.Cube box;
    private final List<Face> faces = new ArrayList<>(10);
    private float topY, rearZ;

    private record Corner(float x, float y, float z, float u, float v) {
        Corner mid(Corner other) {
            return new Corner(x, JOINT, z, (u + other.u) / 2, (v + other.v) / 2);
        }
    }

    private record Face(boolean lower, float nx, float ny, float nz, Corner[] corners) {}

    public LegMesh(ModelPart.Cube box, VertexConsumer consumer) {
        this.box = box;
        if (box.minY != 0 || box.maxY != 12 || box.minZ != -2 || box.maxZ != 2
                || box.maxX - box.minX != 4) return;
        // The wrapper only exists during construction. Never cache a frame's buffer.
        box.compile(new PoseStack().last(), new VertexConsumerWrapper(consumer) {
            final Corner[] quad = new Corner[4];
            int count;
            @Override
            public void addVertex(float x, float y, float z, int color, float u, float v,
                                  int overlay, int light, float nx, float ny, float nz) {
                quad[count++] = new Corner(x, y, z, u, v);
                if (count == 4) {
                    split(quad, nx, ny, nz);
                    count = 0;
                }
            }
        }, 0, 0, -1);
    }

    private void split(Corner[] quad, float nx, float ny, float nz) {
        if (ny != 0) {
            if (ny < 0) {
                topY = quad[0].y;
                rearZ = Math.abs(quad[0].z);
            }
            faces.add(new Face(quad[0].y > JOINT, nx, ny, nz, quad.clone()));
            return;
        }
        // Mirrored armor reverses winding. Keep the original vertex order.
        if (quad[0].y != quad[1].y || quad[2].y != quad[3].y || quad[0].y == quad[2].y) return;
        boolean lower = quad[0].y > JOINT;
        Corner a = quad[0].mid(quad[3]), b = quad[1].mid(quad[2]);
        faces.add(new Face(lower, nx, ny, nz, new Corner[]{quad[0], quad[1], b, a}));
        faces.add(new Face(!lower, nx, ny, nz, new Corner[]{a, b, quad[2], quad[3]}));
    }

    public boolean render(PoseStack.Pose pose, VertexConsumer out, int light, int overlay,
                          int color, float bend, float waist) {
        if (faces.size() != 10) return false;
        float sin = Mth.sin(bend), cos = Mth.cos(bend);
        float slope = sin / (1 + cos);
        // Tuck the upper rear edge against the belt as the knee comes
        // forward. Only the rear corners move. Keep a full-width front.
        float rise = rearZ * Mth.sin(waist);
        float inset = rearZ * (1 - Mth.cos(waist));
        float back = (float)Math.atan2(inset, JOINT - rearZ * slope - topY + rise);
        Vector3f scratch = new Vector3f();
        for (int i = 0; i < faces.size(); i++) {
            Face f = faces.get(i);
            float tilt = f.ny < 0 ? waist / 2 : f.nz > 0 ? back : 0;
            float c = f.lower ? cos : Mth.cos(tilt), s = f.lower ? sin : Mth.sin(tilt);
            pose.transformNormal(f.nx, c * f.ny - s * f.nz, s * f.ny + c * f.nz, scratch);
            float nx = scratch.x, ny = scratch.y, nz = scratch.z;
            for (Corner p : f.corners) {
                float y = p.y, z = p.z;
                if (p.y == JOINT) {
                    // Both segments meet on the same bisector. The seam stays
                    // watertight even when the boot and pants have different widths.
                    y -= z * slope;
                } else if (f.lower) {
                    y = JOINT + cos * (p.y - JOINT) - sin * p.z;
                    z = sin * (p.y - JOINT) + cos * p.z;
                } else if (p.z > 0) {
                    y -= rise;
                    z -= inset;
                }
                pose.pose().transformPosition(p.x, y, z, scratch);
                out.addVertex(scratch.x, scratch.y, scratch.z, color, p.u, p.v, overlay, light, nx, ny, nz);
            }
        }
        return true;
    }
}
