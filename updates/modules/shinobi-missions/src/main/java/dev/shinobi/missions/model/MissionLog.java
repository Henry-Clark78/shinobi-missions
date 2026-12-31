package dev.shinobi.missions.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * Immutable player data. Rejected transitions return the same log.
 * A successful claim consumes the active mission before experience is paid.
 */
public record MissionLog(long points, long completed, Optional<ActiveMission> active) {
    public static final MissionLog EMPTY = new MissionLog(0, 0, Optional.empty());
    private static final Codec<Long> COUNTER = Codec.LONG.validate(value -> value >= 0
            ? DataResult.success(value) : DataResult.error(() -> "Negative counter"));
    public static final Codec<MissionLog> CODEC = RecordCodecBuilder.create(builder -> builder.group(
            COUNTER.fieldOf("points").forGetter(MissionLog::points),
            COUNTER.fieldOf("completed").forGetter(MissionLog::completed),
            ActiveMission.CODEC.optionalFieldOf("active").forGetter(MissionLog::active)
    ).apply(builder, MissionLog::new));

    public MissionLog accept(Rank rank, MissionCatalog catalog) {
        return accept(rank, 1, catalog);
    }

    public MissionLog accept(Rank rank, int slot, MissionCatalog catalog) {
        if (active.isPresent() || slot < 1 || slot > MissionOption.COUNT) return this;
        ActiveMission mission = new ActiveMission(rank, catalog.get(rank), 0, slot, catalog.option(rank, slot));
        return new MissionLog(points, completed, Optional.of(mission));
    }

    public MissionLog recordKill() {
        if (active.isEmpty() || active.get().ready()) return this;
        ActiveMission mission = active.get();
        ActiveMission next = new ActiveMission(mission.rank(), mission.terms(), mission.progress() + 1, mission.slot(), mission.option());
        return new MissionLog(points, completed, Optional.of(next));
    }

    public MissionLog abandon() {
        if (active.isEmpty() || active.get().ready()) return this;
        return new MissionLog(points, completed, Optional.empty());
    }

    public MissionLog claim() {
        if (active.isEmpty() || !active.get().ready()) return this;
        int reward = active.get().terms().points();
        return new MissionLog(addCapped(points, reward), addCapped(completed, 1), Optional.empty());
    }

    private static long addCapped(long total, int amount) {
        return total > Long.MAX_VALUE - amount ? Long.MAX_VALUE : total + amount;
    }
}
