package dev.shinobi.accessories;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Requests only the sender's own menu. All transfers use vanilla inventory packets. */
public record OpenAccessories() implements CustomPacketPayload {
    static final Type<OpenAccessories> TYPE = new Type<>(Accessories.id("open"));
    static final StreamCodec<ByteBuf, OpenAccessories> CODEC = StreamCodec.unit(new OpenAccessories());

    @Override public Type<OpenAccessories> type() { return TYPE; }

    void handle(IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
                || player.isSleeping() || player.containerMenu != player.inventoryMenu
                || !player.inventoryMenu.getCarried().isEmpty()) return;
        // Opening from E bypasses the ordinary inventory close packet. Return
        // ingredients in the 2x2 grid before changing the active container.
        player.inventoryMenu.removed(player);
        player.inventoryMenu.broadcastChanges();
        player.openMenu(new SimpleMenuProvider((id, inventory, owner) -> new AccessoryMenu(id, inventory),
                Component.translatable("container.shinobi_accessories.title")));
    }
}
