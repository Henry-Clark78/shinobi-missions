package dev.shinobi.missions.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.Map;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record MissionCatalog(Map<Rank, MissionTerms> offers, Map<String, MissionOption> options) {
    public MissionCatalog(Map<Rank, MissionTerms> offers) {
        this(offers, Map.of());
    }

    public MissionOption option(Rank rank, int slot) {
        return options.getOrDefault(MissionOption.id(rank, slot), MissionOption.PENDING);
    }

    public static final MissionCatalog DEFAULT = new MissionCatalog(Map.of(
            Rank.D, new MissionTerms(3, 30, 5),
            Rank.C, new MissionTerms(6, 70, 12),
            Rank.B, new MissionTerms(12, 160, 28),
            Rank.A, new MissionTerms(20, 300, 55),
            Rank.S, new MissionTerms(35, 600, 110)
    ));

    private static final Codec<Map<Rank, MissionTerms>> REWARDS = Codec.unboundedMap(Rank.CODEC, MissionTerms.CODEC)
            .comapFlatMap(map -> map.size() == Rank.values().length
                    ? DataResult.success(map)
                    : DataResult.error(() -> "Missing rank"), map -> map);

    public static final Codec<MissionCatalog> CODEC = RecordCodecBuilder.create(b -> b.group(
            REWARDS.fieldOf("offers").forGetter(MissionCatalog::offers),
            Codec.unboundedMap(Codec.STRING, MissionOption.CODEC).fieldOf("options").forGetter(MissionCatalog::options)
    ).apply(b, MissionCatalog::new));

    public MissionCatalog {
        options = Map.copyOf(options);
        offers = Map.copyOf(offers);
        if (offers.size() != Rank.values().length) {
            throw new IllegalArgumentException("必须配置 D、C、B、A、S 五个等级");
        }
    }

    public MissionTerms get(Rank rank) {
        return offers.get(rank);
    }
}
