package dev.shinobi.missions.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record MissionOption(String name, String target) {
    public static final int COUNT = 5;
    public static final MissionOption PENDING = new MissionOption("待定", "待定");
    public static final Codec<MissionOption> CODEC = RecordCodecBuilder.create(b -> b.group(
            Codec.STRING.fieldOf("name").forGetter(MissionOption::name),
            Codec.STRING.fieldOf("target").forGetter(MissionOption::target)
    ).apply(b, MissionOption::new));

    public static String id(Rank rank, int slot) {
        if (slot < 1 || slot > COUNT) throw new IllegalArgumentException("无效任务编号");
        return rank.name() + "0" + slot;
    }
}
