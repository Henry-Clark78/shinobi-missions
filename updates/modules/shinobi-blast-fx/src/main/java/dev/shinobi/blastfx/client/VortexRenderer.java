package dev.shinobi.blastfx.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.shinobi.blastfx.BlastFx;
import dev.shinobi.blastfx.mixin.TrailAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Local coordinates: +Z follows the original shot; X and Y span its cone. */
public final class VortexRenderer {
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(
            BlastFx.ID, "textures/entity/vortex.png");
    private static final float WHITE_PIXEL = 127f / 128f;
    private static final int[] SPARK = {0xff6e0d, 0xffad12, 0xffea70, 0xff4920, 0xfffacc};

    private final VertexConsumer buffer;
    private final Matrix4f pose;
    private final TrailAccess trail;
    private final float head, tail, time, fade, inside;
    private final boolean far;
    private final float[] ray = new float[5];
    private final Point[] a = row(), b = row();

    private static Point[] row() {
        Point[] points = new Point[10];
        for (int i = 0; i < points.length; i++) points[i] = new Point();
        return points;
    }

    private static final class Point {
        float x, y, z, u, v, alpha;
        void set(float r, float angle, float z, float u, float v, float alpha) {
            this.x = r * Mth.cos(angle);
            this.y = r * Mth.sin(angle);
            this.z = z;
            this.u = u;
            this.v = v;
            this.alpha = alpha;
        }
    }

    public static void draw(Entity entity, float partialTick, PoseStack poses, MultiBufferSource buffers) {
        TrailAccess trail = (TrailAccess) entity;
        float length = trail.blastfx$length();
        float idle = trail.blastfx$idle(partialTick);
        float previous = Math.max(0, Mth.ceil(length) - 1);
        float front = Mth.lerp(saturate(idle), previous, length);
        if (front <= 0.58f || idle >= 10) return;
        poses.pushPose();
        try {
            poses.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
            poses.mulPose(Axis.XP.rotationDegrees(entity.getXRot()));
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(ATLAS));
            var effect = new VortexRenderer(entity, partialTick, poses.last().pose(), buffer, front, idle);
            effect.render();
        } finally {
            poses.popPose();
        }
    }

    private VortexRenderer(Entity entity, float partial, Matrix4f pose, VertexConsumer buffer,
                           float head, float idle) {
        this.buffer = buffer;
        this.pose = pose;
        this.trail = (TrailAccess) entity;
        this.head = head;
        this.time = entity.tickCount + partial;
        fade = saturate((idle - 1) / 9);
        tail = Mth.lerp(fade * fade * (2 - fade), 0.55f, head);
        var view = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vec3 camera = view.getPosition().subtract(entity.position());
        double along = camera.dot(entity.getLookAngle());
        float side = (float) Math.sqrt(Math.max(0, camera.lengthSqr() - along*along));
        // Looking into the advancing front should show the full rolling head.
        // Looking out along the shot should leave a clear path to the target.
        float lookingForward = ease(0, 0.74f, (float) new Vec3(view.getLookVector()).dot(entity.getLookAngle()));
        inside = (1 - ease(0.45f, 1.95f, side)) * (1 - ease(0, 2, (float) -along))
                * (1 - ease(1, 3, (float) along)*(1-lookingForward));
        far = camera.lengthSqr() > 38*38
                || Minecraft.getInstance().options.particles().get() == ParticleStatus.MINIMAL;
    }

    private void render() {
        // The caster looks down the open centre of the vortex. From the side,
        // a hot, narrower jet stays connected when a fin sweeps into the ground.
        if (inside < 0.99f) core();
        for (int i = 0; i < 3; i++) {
            plume(i,false);
            if (!far) plume(i,true);
            crest(i);
            if (inside < 0.99f) front(i);
        }
        ParticleStatus particles = Minecraft.getInstance().options.particles().get();
        if (particles != ParticleStatus.MINIMAL) {
            boolean light = far || particles == ParticleStatus.DECREASED;
            sparks(light ? 32 : 98);
            spray(light ? 14 : 50);
        }
    }

    private static float saturate(float f) { return Mth.clamp(f, 0, 1); }
    private static float ease(float from, float to, float v) {
        float u = saturate((v - from) / (to - from));
        return u*u*(3-2*u);
    }
    static float radius(float z) { return 0.55f + z * (3.95f / 24f); }
    private float twist(float z) {
        return 0.195f*z + 1.63f*(float)Math.log1p(0.53f*z) - 0.213f*time;
    }
    private float width(float z) {
        return radius(z) * (0.16f + 0.84f*ease(0.5f, 2.8f, z)) * (1 - 0.23f*fade);
    }
    private float opacity(float z) {
        return (1 - ease(0.53f, 1, fade)) * ease(tail, tail + Math.min(0.40f+fade*2, (head-tail)*0.50f), z)
                * (1 - inside * (1 - ease(1.23f, 2.59f, z)));
    }

    private void core() {
        int n = Math.max(2, Mth.ceil((head-tail)*(far ? 1.3f : 2.5f)));
        int facets = far ? 4 : 7;
        Point[] prev = a, curr = b;
        for (int i = 0; i <= n; i++) {
            float z = Mth.lerp(i/(float)n, tail, head);
            float angle = twist(z) * 0.68f;
            float r = width(z) * (0.27f + 0.058f*Mth.sin(z*2.2f-time*1.14f))
                    * (0.45f + 0.55f*ease(0, radius(z)*0.65f, head-z));
            float alpha = opacity(z) * (1-inside) * (1 - ease(0, 0.80f, fade));
            for (int j = 0; j <= facets; j++) {
                float s = j / (float)facets;
                curr[j].set(r, angle + Mth.TWO_PI*s, z, z*0.118f-time*0.085f,
                        (32.5f + 31*s)/128, alpha);
            }
            if (i != 0) join(prev,curr,facets);
            Point[] t = prev; prev = curr; curr = t;
        }
    }

    private float armAngle(int arm) {
        return switch (arm) {
            case 0 -> 0;
            case 1 -> 2.23f;
            default -> 4.27f;
        };
    }

    private void plume(int arm, boolean outer) {
        int n = Math.max(2, Mth.ceil((head-tail)*(far ? 2 : 4)));
        int across = far || outer ? 4 : 6;
        Point[] prev = a, curr = b;
        for (int i = 0; i <= n; i++) {
            float z = Mth.lerp(i/(float)n, tail, head);
            float a0 = twist(z) + armAngle(arm);
            float swing = Mth.sin(z*1.13f-time*0.73f+arm*3.7f);
            float flutter = Mth.sin(z*2.5f - time*1.54f + arm*0.86f);
            float ripple = Mth.sin(z*0.84f - time*0.55f + arm*2.3f);
            float r = width(z) * (0.98f + 0.12f*swing + 0.084f*flutter);
            float window = ease(0, 1.1f, head-z);
            float tailFlare = ease(0.04f, 0.58f, fade);
            float bow = ease(0, radius(z)*0.85f, head-z);
            float alpha = opacity(z) * ease(0, 0.30f*radius(z), head-z);
            if (outer) {
                alpha *= window * (0.88f + 0.12f*inside) * ease(-0.22f,0.54f,ripple + 0.40f*flutter);
            } else {
                alpha *= 1 - ease(0.16f,0.88f,fade)*ease(-0.98f, 0.07f, ripple);
            }
            for (int j = 0; j <= across; j++) {
                float v = j/(float)across;
                float angle, radial, u, tex;
                if (outer) {
                    angle = a0 + 1.07f + 0.96f*v + 0.26f*ripple;
                    radial = r*(0.71f + 0.46f*v + 0.10f*ripple + 0.12f*tailFlare);
                    u = z*0.064f - time*0.049f + arm*.57f;
                    tex = (96.5f+28.5f*v)/128;
                } else {
                    angle = a0 + 1.80f*v - 0.50f*v*v + 0.18f*swing + 0.07f*flutter;
                    float inner = 0.12f + 0.41f*inside;
                    radial = r * (inner + v*(1.31f - inner)) * (0.60f + 0.40f*bow) + r*v*0.14f*tailFlare;
                    u = z*0.070f - time*0.051f + arm*0.45f + 0.012f*swing;
                    tex = (0.5f+31*v)/128;
                }
                curr[j].set(radial, angle, z, u, tex, alpha);
            }
            if (i != 0) join(prev,curr,across);
            Point[] t = prev; prev = curr; curr = t;
        }
    }

    /** Fold the forward rim back onto the cone. It peels outward as the trail expires. */
    private void crest(int arm) {
        float extent = Math.min(width(head), (head-tail)*0.85f);
        if (extent < 0.08f) return;
        float angle = twist(head)+armAngle(arm)+2.12f;
        int n = far ? 10 : 19;
        int across = far ? 3 : 6;
        Point[] prev = a, curr = b;
        for (int i = 0; i <= n; i++) {
            float s = i/(float)n;
            float edge = 0.22f+0.78f*Mth.sin(Mth.PI*s);
            for (int j = 0; j <= across; j++) {
                float v = j/(float)across;
                float z = head - extent*(0.02f + 0.70f*s*s + 0.27f*v*v);
                float r = width(z) * (0.14f+0.34f*inside+(0.61f-0.18f*inside)*s+0.81f*v*edge+0.20f*fade);
                float a = angle - 2.45f*s - 0.54f*v - fade*0.74f;
                float u = 0.41f*s + time*0.032f + arm*0.5f;
                float alpha = opacity(z)*ease(0,0.12f,s)*(1-ease(0.72f,1,s));
                curr[j].set(r, a, z, u, (64.5f+31*v)/128, alpha);
            }
            if (i != 0) join(prev,curr,across);
            Point[] t = prev; prev = curr; curr = t;
        }
    }

    /** Curved face of the blast. Each rolling sector thins and breaks apart at the rim. */
    private void front(int arm) {
        float w = Math.min(width(head), (head-tail)*1.1f);
        if (w < 0.10f) return;
        float angle = twist(head) + arm * Mth.TWO_PI / 3;
        float energy = (1 - inside) * (1 - ease(0.17f, 0.82f, fade));
        int n = far ? 6 : 12;
        int across = far ? 4 : 7;
        Point[] prev = a, curr = b;
        for (int i = 0; i <= n; i++) {
            float s = i/(float)n;
            float u = s*0.42f - time*0.048f + arm*0.37f;
            for (int j = 0; j <= across; j++) {
                float v = j/(float)across;
                float curl = angle + (v-0.5f)*2.78f + 1.68f*(1-s)*(1-s);
                float ripple = Mth.sin(v*6.9f + arm*2.17f - time*0.61f);
                float radius = w*s*(0.94f + ripple*0.074f);
                float z = head - w*(0.026f + (0.43f + 0.094f*ripple) * s*s);
                float opacity = energy * (1 - ease(0.54f + 0.078f*ripple, 1, s));
                curr[j].set(radius, curl, z, u, (64.5f + 31*v)/128, opacity);
            }
            if (i != 0) join(prev, curr, across);
            Point[] prevRow = prev; prev = curr; curr = prevRow;
        }
    }

    private void join(Point[] p, Point[] q, int n) {
        for (int j = 0; j < n; j++) {
            Point l = p[j], r = q[j+1];
            if (l.alpha < 0.01f && r.alpha < 0.01f) continue;
            if (!visible((l.x+r.x)*0.5f, (l.y+r.y)*0.5f, (l.z+r.z)*0.5f)) continue;
            emit(l);
            emit(q[j]);
            emit(r);
            emit(p[j+1]);
        }
    }

    private boolean visible(float x, float y, float z) {
        ray[0] = x;
        ray[1] = y;
        ray[2] = z;
        return trail.blastfx$visible(ray);
    }

    private static float random(int i) {
        int h = (i ^ 0x37abc43d) * 0x7148dd2d;
        h = (h ^ (h >>> 15)) * 0x7feb352d;
        return (h & 65535) / 65536f;
    }

    private void sparks(int count) {
        for (int i = 0; i < count; i++) {
            float seed = random(i);
            float t = time * (0.72f + 0.16f*seed) - random(i+202)*26;
            float z = t - 26*Mth.floor(t/26f);
            if (z < 0.72f || z > head || z < tail-8) continue;
            float a = twist(z)+Mth.TWO_PI*random(i+483)-0.12f*time;
            float w = width(z);
            float r = w*(0.84f+0.51f*seed+0.38f*fade);
            float x = r*Mth.cos(a), y = r*Mth.sin(a);
            if (!visible(x,y,z)) continue;
            float alpha = ease(0.7f+inside, 1.6f+inside,z) * (1-ease(0.81f,1,fade));
            float s = (0.014f + 0.019f*w) * (0.44f+random(i+11)) * alpha;
            spark(x, y, z, s, SPARK[i % SPARK.length], alpha);
        }
    }

    // A short rotating spray rides the front. On impact it rolls outward and cools.
    private void spray(int count) {
        float w = width(head);
        for (int i = 0; i < count; i++) {
            float seed = random(i+946);
            float life = time*0.09f + seed;
            float u = life - Mth.floor(life);
            float z = head - w*(0.12f + u*0.78f)*random(i+1724);
            if (z < 0.78f) continue;
            float a = Mth.TWO_PI*random(i+1123) + twist(head) - u*0.94f - fade;
            float r = w*(0.61f + 0.66f*u + 0.66f*fade);
            float x = r*Mth.cos(a), y = r*Mth.sin(a);
            if (!visible(x,y,z)) continue;
            float alpha = ease(1.2f+inside, 3.3f+inside, head) * (1-ease(0.68f,1,fade));
            float s = (0.013f + 0.025f*w) * (0.44f+random(i+91)) * alpha * Mth.sin(u*Mth.PI);
            spark(x,y,z,s,SPARK[i%SPARK.length],alpha);
        }
    }

    private void spark(float x, float y, float z, float s, int rgb, float opacity) {
        int color = rgb | ((int)(opacity*255) << 24);
        float length = 2.3f*s;
        vertex(x-s,y-s,z, WHITE_PIXEL, WHITE_PIXEL, color);
        vertex(x+s,y-s,z, WHITE_PIXEL, WHITE_PIXEL, color);
        vertex(x+s,y+s,z, WHITE_PIXEL, WHITE_PIXEL, color);
        vertex(x-s,y+s,z, WHITE_PIXEL, WHITE_PIXEL, color);
        vertex(x,y-s,z-length, WHITE_PIXEL, WHITE_PIXEL, color);
        vertex(x,y-s,z+s, WHITE_PIXEL, WHITE_PIXEL, color);
        vertex(x,y+s,z+s, WHITE_PIXEL, WHITE_PIXEL, color);
        vertex(x,y+s,z-length, WHITE_PIXEL, WHITE_PIXEL, color);
    }

    private void emit(Point p) {
        vertex(p.x, p.y, p.z, p.u, p.v, 0xffffff | ((int)(saturate(p.alpha)*255)<<24));
    }

    private void vertex(float x, float y, float z, float u, float v, int color) {
        buffer.addVertex(pose, x, y, z).setColor(color).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0,1,0);
    }
}
