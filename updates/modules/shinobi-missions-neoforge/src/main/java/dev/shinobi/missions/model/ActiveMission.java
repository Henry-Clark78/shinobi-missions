package dev.shinobi.missions.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Objects;

public record ActiveMission(Rank rank, MissionTerms terms, int progress, int slot, MissionOption option) {
    public ActiveMission(Rank rank, MissionTerms terms, int progress) {
        this(rank, terms, progress, 1, MissionOption.PENDING);
    }

    public String label() {
        return MissionOption.id(rank, slot) + " · " + option.name();
    }

    public static final Codec<ActiveMission> CODEC = RecordCodecBuilder.<ActiveMission>create(builder -> builder.group(
            Rank.CODEC.fieldOf("rank").forGetter(ActiveMission::rank),
            MissionTerms.CODEC.fieldOf("terms").forGetter(ActiveMission::terms),
            Codec.intRange(0, MissionTerms.MAX_KILLS).fieldOf("progress").forGetter(ActiveMission::progress),
            Codec.intRange(1, MissionOption.COUNT).optionalFieldOf("slot", 1).forGetter(ActiveMission::slot),
            MissionOption.CODEC.optionalFieldOf("option", MissionOption.PENDING).forGetter(ActiveMission::option)
    ).apply(builder, ActiveMission::new)).validate(active -> active.progress <= active.terms.kills()
            ? DataResult.success(active) : DataResult.error(() -> "Progress exceeds kill goal"));

    public ActiveMission {
        Objects.requireNonNull(rank);
        Objects.requireNonNull(terms);
    }

    public boolean ready() {
        return progress == terms.kills();
    }

    public String counter() {
        return progress + " / " + terms.kills();
    }
}
