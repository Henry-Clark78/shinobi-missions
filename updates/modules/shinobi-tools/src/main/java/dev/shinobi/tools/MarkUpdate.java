package dev.shinobi.tools;

import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Private to the throwing player. UUID guards against stale entity IDs on level changes. */
public record MarkUpdate(int entityId, UUID uuid, boolean present) implements CustomPacketPayload {
    static final Type<MarkUpdate> ID = new Type<>(ResourceLocation.fromNamespaceAndPath(NinjaTools.ID, "mark"));
    static final StreamCodec<ByteBuf, MarkUpdate> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MarkUpdate::entityId,
            UUIDUtil.STREAM_CODEC, MarkUpdate::uuid,
            ByteBufCodecs.BOOL, MarkUpdate::present, MarkUpdate::new);

    @Override
    public Type<MarkUpdate> type() {
        return ID;
    }
}
