package dev.shinobi.missions.network;

import dev.shinobi.missions.ShinobiMissions;
import dev.shinobi.missions.model.Rank;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.Optional;

/** The only client input is an action and the selected rank. */
public record MissionRequest(Action action, Optional<Rank> rank, int slot) implements CustomPacketPayload {
    public enum Action { OPEN, ACCEPT, ABANDON, CLAIM }

    public static final Type<MissionRequest> ID = new Type<>(ShinobiMissions.id("request_v2"));
    public static final StreamCodec<FriendlyByteBuf, MissionRequest> CODEC =
            CustomPacketPayload.codec(MissionRequest::write, MissionRequest::read);

    public static MissionRequest open() {
        return new MissionRequest(Action.OPEN, Optional.empty(), 0);
    }

    public static MissionRequest forRank(Action action, Rank rank, int slot) {
        return new MissionRequest(action, Optional.of(rank), slot);
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.writeEnum(action);
        if (action != Action.OPEN) {
            buffer.writeEnum(rank.orElseThrow());
            buffer.writeVarInt(slot);
        }
    }

    private static MissionRequest read(FriendlyByteBuf buffer) {
        Action action = buffer.readEnum(Action.class);
        return action == Action.OPEN ? open() : forRank(action, buffer.readEnum(Rank.class), buffer.readVarInt());
    }

    @Override
    public Type<MissionRequest> type() {
        return ID;
    }
}
