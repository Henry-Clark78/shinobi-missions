package dev.shinobi.abilities;

import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Declaration order follows the chart clockwise from the top. */
public enum Ability {
    NINJUTSU("忍", "忍术伤害", 10),
    TAIJUTSU("体", "攻击速度", 5),
    GENJUTSU("幻", "失明和黑暗时长", -10),
    INTELLECT("贤", "忍术查克拉消耗", -5),
    STRENGTH("力", "近战攻击力", 1),
    SPEED("速", "移动速度", 5),
    STAMINA("精", "查克拉上限", 10),
    SEALS("印", "固定前摇", 0);

    public static final int MAX = 5;
    public final String glyph;
    public final String effect;
    public final int perPoint;
    public final ResourceLocation id;
    private Holder<Attribute> attribute;

    Ability(String glyph, String effect, int perPoint) {
        this.glyph = glyph;
        this.effect = effect;
        this.perPoint = perPoint;
        this.id = ResourceLocation.fromNamespaceAndPath(Abilities.ID, name().toLowerCase(Locale.ROOT));
    }

    void register(DeferredRegister<Attribute> registry) {
        attribute = registry.register(id.getPath(), () ->
                new RangedAttribute(id.toLanguageKey("attribute"), 1, 1, MAX).setSyncable(true));
    }

    public Holder<Attribute> attribute() {
        return attribute;
    }

    public double value(Player player) {
        return player.getAttributeValue(attribute);
    }

    public double bonus(Player player) {
        return (value(player) - 1) * perPoint;
    }

    public double multiplier(Player player) {
        return 1 + bonus(player) / 100;
    }

    public static int cost(Player player, int original) {
        if (original <= 0 || player == null) return original;
        return Math.max(1, (int) Math.round(original * INTELLECT.multiplier(player)));
    }

    /** Kept for integrations compiled against 1.0.0. Timings are now fixed. */
    @Deprecated
    public static int sealTicksSaved(Player player) { return 0; }
}
