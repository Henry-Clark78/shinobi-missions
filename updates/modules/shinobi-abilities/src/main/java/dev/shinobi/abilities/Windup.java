package dev.shinobi.abilities;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import java.util.function.Supplier;

/** A successful cast request takes a snapshot. Only the caster receives it. */
public record Windup(String id, int duration) {
    public static final int BASE_TICKS = 20;
    public static final int EARTH_WALL_TICKS = 10;
    private static final DeferredRegister<AttachmentType<?>> DATA =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Abilities.ID);
    private static final StreamCodec<ByteBuf, Windup> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, Windup::id, ByteBufCodecs.VAR_INT, Windup::duration, Windup::new);
    public static final Supplier<AttachmentType<Windup>> ACTIVE = DATA.register("windup", () ->
            AttachmentType.builder(() -> new Windup("", 0))
                    .sync((holder, recipient) -> holder == recipient, CODEC).build());

    static void register(IEventBus bus) {
        DATA.register(bus);
    }

    public static int ticksFor(String id) {
        return "earth_wall".equals(id) ? EARTH_WALL_TICKS : BASE_TICKS;
    }

    public static Windup begin(Player player, String id) {
        return new Windup(id, ticksFor(id));
    }
}
