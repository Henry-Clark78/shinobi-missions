package dev.shinobi.missions.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** The goal and rewards offered at the moment a mission is accepted. */
public record MissionTerms(int kills, int experience, int points) {
    public static final int MAX_KILLS = 9999;
    public static final int MAX_REWARD = 99999;

    public static final Codec<MissionTerms> CODEC = RecordCodecBuilder.create(builder -> builder.group(
            Codec.intRange(1, MAX_KILLS).fieldOf("kills").forGetter(MissionTerms::kills),
            Codec.intRange(0, MAX_REWARD).fieldOf("experience").forGetter(MissionTerms::experience),
            Codec.intRange(0, MAX_REWARD).fieldOf("points").forGetter(MissionTerms::points)
    ).apply(builder, MissionTerms::new));

    public MissionTerms {
        if (kills < 1 || kills > MAX_KILLS) {
            throw new IllegalArgumentException("kills 必须在 1 到 " + MAX_KILLS + " 之间");
        }
        if (experience < 0 || experience > MAX_REWARD || points < 0 || points > MAX_REWARD) {
            throw new IllegalArgumentException("experience 和 points 必须在 0 到 " + MAX_REWARD + " 之间");
        }
    }
}
