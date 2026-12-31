package dev.shinobi.tools.client;

import java.util.List;

/** Local X points right, local Y down. Keep the edge compass independent of pitch. */
record Bearing(double right, double down) {
    static Bearing from(double dx, double dz, double yaw) {
        double angle = Math.toRadians(yaw);
        double sin = Math.sin(angle), cos = Math.cos(angle);
        return new Bearing(-dx * cos - dz * sin, dx * sin - dz * cos);
    }

    float rotation() {
        return (float)Math.atan2(right, -down);
    }

    // The first row of the outlined arrow spans x = +/- 1.5 at y = -5.5.
    // Its outer corner stays exactly on the border as the arrow turns up to 45°.
    float inset() {
        double x = Math.abs(right), y = Math.abs(down);
        double length = Math.hypot(x, y);
        return length == 0 ? 5.5f : (float)((5.5 * Math.max(x, y) + 1.5 * Math.min(x, y)) / length);
    }

    record Slot(float x, float y, boolean side) {}

    // Use the actual orthographic bounds, which can be fractional at GUI scale 3.
    // Only move along an edge when there are multiple knives on the same bearing.
    Slot place(float width, float height, List<Slot> taken) {
        boolean side = Math.abs(right) > Math.abs(down);
        float center = (side ? height : width) / 2;
        float start = side ? (right < 0 ? Math.min(center, 95) : 19)
                : (down < 0 ? Math.min(center, 104) : 9);
        float end = side ? height - 19 : width - 37;
        double ratio = side ? down / Math.abs(right) : right / Math.max(.0001, Math.abs(down));
        float ideal = center + (float)(ratio * (ratio < 0 ? center - start : end - center));
        float inset = inset();
        float edge = side ? (right < 0 ? inset : width - inset) : (down < 0 ? inset : height - inset);
        int step = side ? 14 : 42;
        for (int i = 0; i <= 2 * ((end - start) / step + 1); i++) {
            float coordinate = ideal + ((i + 1) / 2) * (i % 2 == 1 ? step : -step);
            if (coordinate < start - .01f || coordinate > end + .01f) continue;
            Slot slot = side ? new Slot(edge, coordinate, true) : new Slot(coordinate, edge, false);
            boolean free = true;
            for (Slot other : taken) {
                if (Math.abs(slot.x - other.x) < 41.5f && Math.abs(slot.y - other.y) < 13.5f) {
                    free = false;
                    break;
                }
            }
            if (free) return slot;
        }
        return null;
    }
}
