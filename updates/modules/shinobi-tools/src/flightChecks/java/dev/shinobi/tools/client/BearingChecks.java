package dev.shinobi.tools.client;

import java.util.ArrayList;
import java.util.List;

/** Pure compass/layout regressions. Runs without a client, world or minimap. */
public final class BearingChecks {
    public static void main(String[] args) {
        for (int yaw = -360; yaw <= 360; yaw++) {
            double a = Math.toRadians(yaw);
            double dx = -Math.sin(a), dz = Math.cos(a);
            Bearing front = Bearing.from(dx, dz, yaw);
            Bearing right = Bearing.from(-dz, dx, yaw);
            assert Math.abs(front.right()) < 1e-8 && front.down() < -.999;
            assert Math.abs(right.down()) < 1e-8 && right.right() > .999;
            assert Math.abs(right.rotation() - Math.PI/2) < 1e-6;
        }
        layout(320, 240);
        layout(427, 240);
        layout(1280 / 3f, 720 / 3f);
        layout(1366 / 3f, 768 / 3f);
        layout(640, 360);
        layout(1280, 720);
        System.out.println("Passed compass rotations, four-way HUD and crowded-bearing layout checks.");
    }

    private static void layout(float width, float height) {
        for (int yaw = 0; yaw < 360; yaw++) {
            var used = new ArrayList<Bearing.Slot>();
            for (int offset = 0; offset < 360; offset += 90) {
                Bearing bearing = Bearing.from(0, 1, yaw + offset);
                Bearing.Slot slot = bearing.place(width, height, used);
                assert slot != null : width + "x" + height + " at " + yaw + " / " + offset;
                assert !used.contains(slot);
                double gap = slot.side() ? Math.min(slot.x(), width - slot.x()) : Math.min(slot.y(), height - slot.y());
                assert Math.abs(gap - bearing.inset()) < .0001 : slot;
                double angle = bearing.rotation();
                double normal = Math.abs(slot.side() ? Math.sin(angle) : Math.cos(angle));
                double tangent = Math.abs(slot.side() ? Math.cos(angle) : Math.sin(angle));
                assert Math.abs(gap - 5.5 * normal - 1.5 * tangent) < .0001 : "not flush " + slot;
                if (yaw == 0) {
                    switch (offset) {
                        case 0 -> { assert slot.x() == width/2 && slot.y() < height/2; }
                        case 90 -> { assert slot.x() < width/2 && slot.y() == height/2; }
                        case 180 -> { assert slot.x() == width/2 && slot.y() > height/2; }
                        case 270 -> { assert slot.x() > width/2 && slot.y() == height/2; }
                    }
                }
                used.add(slot);
            }
        }
        var crowded = new ArrayList<Bearing.Slot>();
        for (int i = 0; i < 4; i++) {
            var slot = Bearing.from(0, 10 + i, 0).place(width, height, crowded);
            assert slot != null;
            for (var other : crowded) assert Math.abs(other.x() - slot.x()) >= 32;
            crowded.add(slot);
        }
        assert !Bearing.from(0, 1, 0).place(width, height, List.of()).side();
    }
}
