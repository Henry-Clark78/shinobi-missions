package dev.shinobi.missions.client;

import dev.shinobi.missions.model.Rank;
import net.minecraft.client.gui.GuiGraphics;

final class ScrollStyle {
    static final int INK = 0xFF36281F;
    static final int SOFT_INK = 0xFF655041;
    static final int RED = 0xFF972F21;
    static final int TEAL = 0xFF215647;
    static final int PAPER = 0xFFFFEDD0;
    static final int RULE = 0x754F301A;

    private ScrollStyle() {}

    static int rankColor(Rank rank) {
        return switch (rank) {
            case D -> 0xFF326753;
            case C -> 0xFF2F576D;
            case B -> 0xFF6A446D;
            case A -> 0xFF955212;
            case S -> RED;
        };
    }

    static void clippedBox(GuiGraphics draw, int x, int y, int w, int h, int color) {
        draw.fill(x + 1, y, x + w - 1, y + h, color);
        draw.fill(x, y + 1, x + 1, y + h - 1, color);
        draw.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    static void diamond(GuiGraphics draw, int x, int y, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int extent = radius - Math.abs(dy);
            draw.fill(x - extent, y + dy, x + extent + 1, y + dy + 1, color);
        }
    }

    static void progressBar(GuiGraphics draw, int x, int y, int w, int current, int total) {
        clippedBox(draw, x, y, w, 6, 0xFF836646);
        draw.fill(x + 1, y + 1, x + w - 1, y + 5, 0xFFE1CA9F);
        if (current > 0) {
            int length = Math.max(1, (w - 2) * current / total);
            draw.fill(x + 1, y + 1, x + 1 + length, y + 5, current == total ? TEAL : RED);
            draw.fill(x + 1, y + 1, x + 1 + length, y + 2, 0x49FFDE82);
        }
        if (total <= 20) {
            for (int i = 1; i < total; i++) {
                int divider = x + 1 + (w - 2) * i / total;
                draw.fill(divider, y + 1, divider + 1, y + 5, 0x66836243);
            }
        }
    }
}
