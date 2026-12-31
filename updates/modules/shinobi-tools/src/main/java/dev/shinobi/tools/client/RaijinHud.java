package dev.shinobi.tools.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.shinobi.tools.ThrownTool;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;

final class RaijinHud {
    private static final int INK = 0xff241806;
    private static final int YELLOW = 0xffffdc25;
    private static final int LIGHT = 0xfffff4ac;

    private RaijinHud() {}

    static void draw(GuiGraphics gui, Minecraft mc, List<ThrownTool> marks,
                     List<RaijinClient.Seal> seals, RaijinClient.Aim aim) {
        int width = gui.guiWidth(), height = gui.guiHeight();
        var window = mc.getWindow();
        float viewWidth = (float)(window.getWidth() / window.getGuiScale());
        float viewHeight = (float)(window.getHeight() / window.getGuiScale());
        var camera = mc.gameRenderer.getMainCamera();
        var player = mc.player;
        var feet = player.getPosition(camera.getPartialTickTime());
        var slots = new ArrayList<Bearing.Slot>();
        var ordered = new ArrayList<>(marks);
        ordered.sort(Comparator.comparingDouble(k -> RaijinClient.selected(k) ? -1 : k.distanceToSqr(feet)));
        for (ThrownTool knife : ordered) {
            var delta = knife.getPosition(camera.getPartialTickTime()).subtract(feet);
            if (delta.lengthSqr() < .25) continue;
            var bearing = !knife.embedded() && delta.horizontalDistanceSqr() < .25
                    ? new Bearing(0, -delta.y) : Bearing.from(delta.x, delta.z, camera.getYRot());
            var slot = bearing.place(viewWidth, viewHeight, slots);
            if (slot == null) continue;
            slots.add(slot);
            float x = slot.x(), y = slot.y();
            boolean selected = RaijinClient.selected(knife);
            String distance = Math.max(1, Math.round(delta.length())) + "m";
            int textWidth = mc.font.width(distance);
            // Keep the text in the same thin strip as the arrow. In particular
            // the rear marker overlays the bottom of the existing hotbar.
            int tx = slot.side() && x > width / 2f ? Math.round(x) - 9 - textWidth : Math.round(x) + 9;
            int ty = slot.side() ? Math.round(y) - 4 : (y < height / 2f ? 1 : (int)viewHeight - 9);
            var pose = gui.pose();
            pose.pushPose();
            pose.translate(x, y, 0);
            pose.mulPose(Axis.ZP.rotation(bearing.rotation()));
            new Pixels(gui).arrow(selected);
            pose.popPose();
            var background = new Pixels(gui);
            background.rect(tx - 2, ty - 1, tx + textWidth + 2, ty + 9, 0xb3181207);
            if (selected) background.rect(tx - 2, ty + 8, tx + textWidth + 2, ty + 9, YELLOW);
            gui.drawString(mc.font, distance, tx, ty, selected ? 0xffffffff : 0xffffe262, true);
        }
        for (var seal : seals) {
            int x = Math.round((1 + seal.x()) * viewWidth * .5f);
            int bottom = Math.round((1 + seal.y()) * viewHeight * .5f) - 4;
            if (aim != null && aim.entity() == seal.entity()) {
                bottom = Math.min(bottom, Math.round((1 + aim.y()) * viewHeight * .5f) - 13);
            }
            new Pixels(gui).kunai(x, bottom);
        }
        if (aim != null) {
            int x = Math.round((1 + aim.x()) * viewWidth * .5f);
            int y = Math.round((1 + aim.y()) * viewHeight * .5f);
            Pixels pixels = new Pixels(gui);
            for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) {
                int bx = x + sx * 9, by = y + sy * 9;
                int left = bx - (sx > 0 ? 4 : 0), top = by - (sy > 0 ? 4 : 0);
                pixels.rect(left - 1, by - 1, left + 6, by + 2, INK);
                pixels.rect(bx - 1, top - 1, bx + 2, top + 6, INK);
                pixels.rect(left, by, left + 5, by + 1, YELLOW);
                pixels.rect(bx, top, bx + 1, top + 5, YELLOW);
            }
        }
        gui.flush();
    }

    /** Batch pixel shapes into the current GUI buffer, including Xaero's map transform. */
    static final class Pixels {
        private final Matrix4f pose;
        private final VertexConsumer buffer;

        Pixels(GuiGraphics gui) {
            pose = gui.pose().last().pose();
            buffer = gui.bufferSource().getBuffer(RenderType.gui());
        }

        void rect(float l, float t, float r, float b, int color) {
            buffer.addVertex(pose, r, b, 0).setColor(color);
            buffer.addVertex(pose, r, t, 0).setColor(color);
            buffer.addVertex(pose, l, t, 0).setColor(color);
            buffer.addVertex(pose, l, b, 0).setColor(color);
        }

        // Down-pointing blade, wrapped grip and open ring. Draw in the HUD so
        // the small personal mark stays readable even behind a wall.
        private static final String[] SEAL = {
                "   ###   ",
                "  #wwg#  ",
                " #w###g# ",
                " #w# #g# ",
                " #y###d# ",
                "  #ygd#  ",
                "   #d#   ",
                "   #w#   ",
                "   #d#   ",
                "   #w#   ",
                "  #wyg#  ",
                " #wwygd# ",
                "#wwyygdd#",
                " #wyygd# ",
                "  #wyg#  ",
                "  #wgd#  ",
                "   #y#   ",
                "   #g#   ",
                "    #    "
        };

        void kunai(int x, int bottom) {
            for (int row = 0; row < SEAL.length; row++) {
                String line = SEAL[row];
                for (int col = 0; col < line.length(); col++) {
                    int color = switch (line.charAt(col)) {
                        case '#' -> INK;
                        case 'w' -> 0xfffffbc4;
                        case 'y' -> YELLOW;
                        case 'g' -> 0xffffa411;
                        case 'd' -> 0xffbe5f00;
                        default -> 0;
                    };
                    if (color == 0) continue;
                    int left = x + col - 4, top = bottom - SEAL.length + row;
                    rect(left, top, left + 1, top + 1, color);
                }
            }
        }

        void diamond(int radius, int color) {
            for (int i = 0; i < radius; i++) {
                rect(-radius + i, -i-1, radius - i, i+1, color);
            }
        }

        void arrow(boolean selected) {
            // Stepped tip and short shaft stay legible at GUI scale 1.
            for (int row = 0; row < 5; row++) {
                float w = row + 1.5f;
                rect(-w, row - 5.5f, w, row - 2.5f, INK);
            }
            rect(-2.5f, -1.5f, 2.5f, 4.5f, INK);
            for (int row = 0; row < 5; row++) {
                float w = row + .5f;
                rect(-w, row - 4.5f, w, row - 3.5f, YELLOW);
            }
            rect(-1.5f, -.5f, 1.5f, 3.5f, YELLOW);
            rect(-.5f, -4.5f, .5f, 1.5f, selected ? 0xffffffff : LIGHT);
        }
    }
}
