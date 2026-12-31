package dev.shinobi.clone;

public final class Rules {
    public static final String TECHNIQUE = "shadow_clone";
    public static final int SLOTS = 7;
    public static final int COST = 30, LIFE = 20 * 40, COOLDOWN = 20 * 2;
    public static final double REACH = 23, STRIKE_RANGE = 2.25;
    private Rules() {}

    public static boolean canAfford(double chakra) {
        return Double.isFinite(chakra) && chakra >= COST;
    }

    public static float vitality(float maxHealth) { return maxHealth / 3f; }

    public static int interval(double attackSpeed, double proficiency) {
        return Math.clamp(Math.round(20 / (Math.clamp(attackSpeed, .4, 2) * proficiency)), 9, 50);
    }
}
