package dev.shinobi.missions.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.Locale;
import java.util.Optional;

public enum Rank {
    D, C, B, A, S;

    public static final Codec<Rank> CODEC = Codec.STRING.comapFlatMap(
            name -> parse(name).map(DataResult::success)
                    .orElseGet(() -> DataResult.error(() -> "Unknown rank " + name)),
            Rank::name);

    public String label() {
        return name() + " 级任务";
    }

    public static Optional<Rank> parse(String value) {
        try {
            return Optional.of(Rank.valueOf(value.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }
}
