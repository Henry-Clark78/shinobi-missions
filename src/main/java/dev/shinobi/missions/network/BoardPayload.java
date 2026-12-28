package dev.shinobi.missions.network;

import dev.shinobi.missions.ShinobiMissions;
import dev.shinobi.missions.model.MissionCatalog;
import dev.shinobi.missions.model.MissionLog;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Only the server sends the player's log, goals and rewards. Updates never force the screen to open. */
public record BoardPayload(boolean open, MissionCatalog catalog, MissionLog log) implements CustomPayload {
    public static final Id<BoardPayload> ID = new Id<>(ShinobiMissions.id("board_v2"));
    public static final PacketCodec<ByteBuf, BoardPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, BoardPayload::open,
            PacketCodecs.codec(MissionCatalog.CODEC), BoardPayload::catalog,
            PacketCodecs.codec(MissionLog.CODEC), BoardPayload::log,
            BoardPayload::new);

    @Override
    public Id<BoardPayload> getId() {
        return ID;
    }
}
