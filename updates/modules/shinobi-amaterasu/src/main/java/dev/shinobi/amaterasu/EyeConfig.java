package dev.shinobi.amaterasu;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class EyeConfig {
    public enum Style { TEAR, PRESSURE }

    public static final ModConfigSpec.EnumValue<Style> STYLE;
    static final ModConfigSpec SPEC;

    static {
        var builder = new ModConfigSpec.Builder();
        STYLE = builder.comment("天照前摇  TEAR 眼角渗血，PRESSURE 视野收紧")
                .defineEnum("style", Style.PRESSURE);
        SPEC = builder.build();
    }

    private EyeConfig() {}
}
