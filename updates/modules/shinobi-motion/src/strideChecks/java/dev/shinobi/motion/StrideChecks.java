package dev.shinobi.motion;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;
import org.joml.Vector3f;

/** CPU-only checks for the two leg segments and all standard player leg layers. */
public final class StrideChecks {
    private record Edge(Vector3f a, Vector3f b) {}
    private record UV(float u, float v) {}

    private static final class Buffer extends VertexConsumerWrapper {
        final List<Vector3f> positions = new ArrayList<>();
        final List<Vector3f> normals = new ArrayList<>();
        final Set<UV> uv = new HashSet<>();

        Buffer() { super(null); }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v,
                              int overlay, int light, float nx, float ny, float nz) {
            assert light == 123 && overlay == 567 && color == 791;
            assert Float.isFinite(x + y + z + u + v + nx + ny + nz);
            positions.add(new Vector3f(x, y, z));
            normals.add(new Vector3f(nx, ny, nz));
            uv.add(new UV(u, v));
        }

        void checkShell() {
            assert positions.size() == 40;
            Set<Edge> edges = new HashSet<>();
            for (int i = 0; i < positions.size(); i += 4) {
                Vector3f a = positions.get(i);
                Vector3f b = new Vector3f(positions.get(i + 1)).sub(a);
                Vector3f c = new Vector3f(positions.get(i + 2)).sub(a);
                assert b.cross(c).normalize().dot(normals.get(i)) > .999f : "Incorrect face normal";
                for (int j = 0; j < 4; j++) {
                    edges.add(new Edge(positions.get(i + j), positions.get(i + (j + 1) % 4)));
                }
            }
            assert edges.size() == 40;
            for (Edge edge : edges) assert edges.contains(new Edge(edge.b, edge.a)) : "Open seam";
        }
    }

    private static void checkLayer(boolean mirrored, float inflation) {
        var pose = new PoseStack().last();
        var box = new ModelPart.Cube(0, 16, -2, 0, -2, 4, 12, 4, inflation, inflation, inflation,
                mirrored, 64, inflation > .25f ? 32 : 64, EnumSet.allOf(Direction.class));
        var source = new Buffer();
        var mesh = new LegMesh(box, source);
        assert source.positions.isEmpty() : "Baking leaked geometry into the frame";
        box.compile(pose, source, 123, 567, 791);
        for (int knee = 0; knee <= 110; knee++) {
            for (int hip = 0; hip <= 80; hip += 10) {
                var result = new Buffer();
                boolean drawn = mesh.render(pose, result, 123, 567, 791,
                        (float)Math.toRadians(knee), (float)Math.toRadians(hip));
                assert drawn;
                result.checkShell();
                assert result.uv.containsAll(source.uv) : "Missing skin corners";
                if (knee == 0 && hip == 0) assert result.positions.containsAll(source.positions);
            }
        }
    }

    private static void checkStride() {
        float last = 0, reach = 0, forward = 0, minClearance = 12;
        for (int i = 0; i <= 12000; i++) {
            float angle = (float)(i * Math.PI / 6000);
            float t = Stride.phase(angle, 1);
            float a = Stride.thigh(t), b = Stride.shin(t);
            assert a <= b && b - a < 1.75f : "Unnatural knee bend";
            if (i > 0) assert Math.abs(a - last) < .002 : "Discontinuous stride";
            last = a;
            float opposite = Stride.phase(angle, -1);
            assert Math.abs(Math.abs(t - opposite) - 12) < .0001 : "Feet out of phase";
            float hip = 11.31f + .33f * (float)Math.cos(2 * angle);
            float sole = 6 * (float)(Math.cos(a) + Math.cos(b)) + 2 * (float)Math.abs(Math.sin(b));
            minClearance = Math.min(minClearance, hip - sole);
            float back = 6 * (float)(Math.sin(a) + Math.sin(b));
            reach = Math.max(reach, back);
            forward = Math.max(forward, -back);
        }
        assert reach >= 11 && forward < 6 : "Stride should drive back, not kick forward";
        assert minClearance > -.07 && minClearance < .05 : "Check ground contact";
    }

    public static void main(String[] args) {
        if (!StrideChecks.class.desiredAssertionStatus()) throw new IllegalStateException("Use -ea");
        checkStride();
        GestureChecks.run();
        for (boolean mirrored : new boolean[]{true, false}) {
            for (float size : new float[]{0, .25f, .5f, 1}) checkLayer(mirrored, size);
        }
        System.out.println("Verified 12001 stride samples and 7992 skin and armor poses");
    }
}
