package dev.shinobi.missions.network;

import dev.shinobi.missions.ShinobiMissions;
import dev.shinobi.missions.model.MissionCatalog;
import dev.shinobi.missions.model.MissionLog;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Only the server sends the player's log, goals and rewards. Updates never force the screen to open. */
public record BoardPayload(boolean open, MissionCatalog catalog, MissionLog log) implements CustomPacketPayload {
    public static final Type<BoardPayload> ID = new Type<>(ShinobiMissions.id("board_v2"));
    public static final StreamCodec<ByteBuf, BoardPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BoardPayload::open,
            ByteBufCodecs.fromCodec(MissionCatalog.CODEC), BoardPayload::catalog,
            ByteBufCodecs.fromCodec(MissionLog.CODEC), BoardPayload::log,
            BoardPayload::new);

    @Override
    public Type<BoardPayload> type() {
        return ID;
    }
}
