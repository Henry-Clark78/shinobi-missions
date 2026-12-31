package dev.shinobi.missions;

import dev.shinobi.missions.model.MissionCatalog;
import dev.shinobi.missions.model.MissionLog;
import dev.shinobi.missions.model.Rank;
import dev.shinobi.missions.network.BoardPayload;
import dev.shinobi.missions.network.MissionRequest;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MissionPayloadTest {
    @Test
    void roundTripsBoardWithActiveMission() {
        var log = MissionLog.EMPTY.accept(Rank.B, 5, MissionCatalog.DEFAULT).recordKill();
        var board = new BoardPayload(true, MissionCatalog.DEFAULT, log);
        var buffer = Unpooled.buffer();
        try {
            BoardPayload.CODEC.encode(buffer, board);
            assertEquals(board, BoardPayload.CODEC.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    @Test
    void roundTripsOpenAndRankRequests() {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            var open = MissionRequest.open();
            var claim = MissionRequest.forRank(MissionRequest.Action.CLAIM, Rank.S, 5);
            MissionRequest.CODEC.encode(buffer, open);
            MissionRequest.CODEC.encode(buffer, claim);
            assertEquals(open, MissionRequest.CODEC.decode(buffer));
            assertEquals(claim, MissionRequest.CODEC.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }
}
