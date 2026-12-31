package dev.shinobi.abilities.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.shinobi.abilities.Ability;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;

import java.util.Locale;

final class Radar {
    private static final Ability[] AXES = Ability.values();
    private static final int GRID = 65;
    private static final int LABEL = 78;
    private static final int NUMBER = 92;
    private static final int MINT = 0xFF97F9E1;
    private static final float DIAGONAL = (float) Math.sqrt(0.5);
    private static final float[] X = {0, DIAGONAL, 1, DIAGONAL, 0, -DIAGONAL, -1, -DIAGONAL};
    private static final float[] Y = {-1, -DIAGONAL, 0, DIAGONAL, 1, DIAGONAL, 0, -DIAGONAL};

    private final VertexConsumer vertices;
    private final Matrix4f pose;
    private final int cx;
    private final int cy;

    private Radar(GuiGraphics gui, int cx, int cy) {
        this.vertices = gui.bufferSource().getBuffer(RenderType.gui());
        this.pose = gui.pose().last().pose();
        this.cx = cx;
        this.cy = cy;
    }

    static void drawIcon(GuiGraphics gui, int cx, int cy) {
        Radar icon = new Radar(gui, cx, cy);
        icon.ring(5, 1, MINT);
        icon.ring(2, 1.3f, MINT);
        gui.flush();
    }

    static int hit(int x, int y) {
        double distance = Math.hypot(x, y);
        if (distance < 10 || distance > 102) return -1;
        int index = Math.floorMod((int) Math.round(Math.atan2(x, -y) * 4 / Math.PI), 8);
        return Math.abs(x * Y[index] - y * X[index]) <= 13 ? index : -1;
    }

    static void draw(GuiGraphics gui, Font font, Player player, int x, int y, int selected) {
        Radar chart = new Radar(gui, x, y);
        chart.dial();
        for (int i = 1; i <= Ability.MAX; i++) {
            boolean edge = i == Ability.MAX;
            chart.ring(GRID * i / (float) Ability.MAX, edge ? 1.0f : 0.65f,
                    edge ? 0xFFB8B79B : 0xFF486470);
        }
        float[] radii = new float[8];
        for (int i = 0; i < AXES.length; i++) {
            radii[i] = GRID * (float) AXES[i].value(player) / Ability.MAX;
            chart.line(0, 0, GRID * X[i], GRID * Y[i], selected == i ? 1.35f : 0.75f,
                    selected == i ? 0xFFFFCA7B : 0xFF728B8C);
        }
        chart.polygon(radii, selected);
        gui.flush();
        for (int i = 0; i < AXES.length; i++) {
            int labelColor = selected == i ? 0xFFFFCD78 : 0xFFFFF4DC;
            centered(gui, font, AXES[i].glyph, x + Math.round(LABEL * X[i]), y + Math.round(LABEL * Y[i]), labelColor);
            String value = format(AXES[i].value(player));
            centered(gui, font, value, x + Math.round(NUMBER * X[i]), y + Math.round(NUMBER * Y[i]),
                    selected == i ? labelColor : MINT);
        }
    }

    static String format(double value) {
        if (Math.abs(value) < 0.005) return "0";
        if (value == Math.rint(value)) return Long.toString(Math.round(value));
        return String.format(Locale.ROOT, "%.2f", value).replaceFirst("\\.?0+$", "");
    }

    static void centered(GuiGraphics gui, Font font, String value, int x, int y, int color) {
        gui.drawString(font, value, x - font.width(value) / 2, y - 4, color, false);
    }

    private void dial() {
        // A single GUI batch draws the circular ink wash, brass edge and tick marks.
        for (int i = 0; i < 128; i++) {
            double a = i * Math.PI / 64;
            double b = (i + 1) * Math.PI / 64;
            float x1 = (float) Math.cos(a), y1 = (float) Math.sin(a);
            float x2 = (float) Math.cos(b), y2 = (float) Math.sin(b);
            triangle(x1 * 100, y1 * 100, x2 * 100, y2 * 100, 0xFF254553, 0xFF101C25);
            line(x1 * 100, y1 * 100, x2 * 100, y2 * 100, 0.8f, 0xFFA18C67);
            if (i % 16 != 0) {
                float length = i % 4 == 0 ? 3.5f : 1.5f;
                line(x1 * (99 - length), y1 * (99 - length), x1 * 99, y1 * 99, 0.8f, 0xFF776F5F);
            }
        }
    }

    private void polygon(float[] radii, int selected) {
        for (int i = 0; i < AXES.length; i++) {
            int next = (i + 1) % AXES.length;
            float x = radii[i] * X[i], y = radii[i] * Y[i];
            float u = radii[next] * X[next], v = radii[next] * Y[next];
            triangle(x, y, u, v, 0xC261ECD4, 0x8D23B9AA);
        }
        for (int i = 0; i < AXES.length; i++) {
            int next = (i + 1) % AXES.length;
            line(radii[i] * X[i], radii[i] * Y[i], radii[next] * X[next], radii[next] * Y[next], 1.35f, MINT);
        }
        for (int i = 0; i < AXES.length; i++) {
            float x = radii[i] * X[i], y = radii[i] * Y[i];
            diamond(x, y, selected == i ? 4 : 2.7f, 0xFF123237);
            diamond(x, y, selected == i ? 3 : 1.8f, selected == i ? 0xFFFFCA7B : 0xFFE3FFF0);
        }
    }

    private void ring(float r, float thickness, int color) {
        for (int i = 0; i < AXES.length; i++) {
            int next = (i + 1) % AXES.length;
            line(r * X[i], r * Y[i], r * X[next], r * Y[next], thickness, color);
        }
    }

    private void vertex(float x, float y, int color) {
        vertices.addVertex(pose, cx + x, cy + y, 0).setColor(color);
    }

    private void triangle(float x, float y, float u, float v, int inner, int outer) {
        vertex(0, 0, inner);
        vertex(u, v, outer);
        vertex(x, y, outer);
        vertex(0, 0, inner);
    }

    private void diamond(float x, float y, float radius, int color) {
        vertex(x, y - radius, color);
        vertex(x - radius, y, color);
        vertex(x, y + radius, color);
        vertex(x + radius, y, color);
    }

    private void line(float x, float y, float u, float v, float thickness, int color) {
        float scale = (float) (thickness * 0.5 / Math.hypot(u - x, v - y));
        float dx = (y - v) * scale, dy = (u - x) * scale;
        vertex(x + dx, y + dy, color);
        vertex(u + dx, v + dy, color);
        vertex(u - dx, v - dy, color);
        vertex(x - dx, y - dy, color);
    }
}
