package dev.shinobi.tools;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Coordinates, ownership, visibility and arrival space are resolved on the server. */
public record RaijinRequest(int entityId) implements CustomPacketPayload {
    public static final Type<RaijinRequest> ID = new Type<>(ResourceLocation.fromNamespaceAndPath(NinjaTools.ID, "raijin"));
    static final StreamCodec<ByteBuf, RaijinRequest> CODEC =
            ByteBufCodecs.VAR_INT.map(RaijinRequest::new, RaijinRequest::entityId);

    @Override
    public Type<RaijinRequest> type() {
        return ID;
    }

    void handle(IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) FlyingRaijin.warp(player, entityId);
    }
}
