package dev.shinobi.missions.network;

import dev.shinobi.missions.ShinobiMissions;
import dev.shinobi.missions.model.Rank;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import java.util.Optional;

/** The only client input is an action and the selected rank. */
public record MissionRequest(Action action, Optional<Rank> rank, int slot) implements CustomPayload {
    public enum Action { OPEN, ACCEPT, ABANDON, CLAIM }

    public static final Id<MissionRequest> ID = new Id<>(ShinobiMissions.id("request_v2"));
    public static final PacketCodec<PacketByteBuf, MissionRequest> CODEC =
            CustomPayload.codecOf(MissionRequest::write, MissionRequest::read);

    public static MissionRequest open() {
        return new MissionRequest(Action.OPEN, Optional.empty(), 0);
    }

    public static MissionRequest forRank(Action action, Rank rank, int slot) {
        return new MissionRequest(action, Optional.of(rank), slot);
    }

    private void write(PacketByteBuf buffer) {
        buffer.writeEnumConstant(action);
        if (action != Action.OPEN) {
            buffer.writeEnumConstant(rank.orElseThrow());
            buffer.writeVarInt(slot);
        }
    }

    private static MissionRequest read(PacketByteBuf buffer) {
        Action action = buffer.readEnumConstant(Action.class);
        return action == Action.OPEN ? open() : forRank(action, buffer.readEnumConstant(Rank.class), buffer.readVarInt());
    }

    @Override
    public Id<MissionRequest> getId() {
        return ID;
    }
}
