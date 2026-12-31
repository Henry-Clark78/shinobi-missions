package dev.shinobi.clone;

public class CloneChecks {
    public static void main(String[] args) {
        assert Rules.SLOTS == 7 && Rules.LIFE == 800 && Rules.COOLDOWN == 40;
        assert Rules.COST == 30 && Rules.canAfford(30);
        for (double shortfall : new double[]{-1, 0, 20, Math.nextDown(30d), Double.NaN,
                Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY}) assert !Rules.canAfford(shortfall);
        for (int i = 0; i < 4000; i++) {
            double chakra = i/7.0;
            assert Rules.canAfford(chakra) == (i >= 210);
            if (Rules.canAfford(chakra)) {
                double after = chakra - Rules.COST;
                assert after >= 0 && Rules.canAfford(after) == (i >= 420);
            }
        }
        assert Rules.vitality(30) == 10 && Rules.vitality(24) == 8;
        assert Math.abs(Rules.vitality(20) - 6.6666666667) < 1e-6;
        assert Rules.interval(.9,1) > Rules.interval(1.6,1);
        assert Rules.interval(1.6,1.2) < Rules.interval(1.6,1);
        assert Summons.LIFE == 1200 && Summons.COOLDOWN == 40;
        assert SummoningMark.DRAW + dev.shinobi.motion.SummonContact.TOUCH < 20;
        assert SummoningMark.HOLD + SummoningMark.FADE < Summons.COOLDOWN;
        System.out.println("Checked fixed chakra cost, both timers, health thirds, slots and strike intervals.");
    }
}
