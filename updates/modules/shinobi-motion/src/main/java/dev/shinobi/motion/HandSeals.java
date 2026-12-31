package dev.shinobi.motion;

import java.util.function.Supplier;
import dev.shinobi.abilities.Windup;
import net.minecraft.ChatFormatting;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.common.Mod;
import shinobi.jutsu.JutsuService;

/** Common logic, also loaded by the integrated server. Never changes inventory contents. */
@Mod(HandSeals.ID)
public final class HandSeals {
    public static final String ID = "shinobi_motion";

    private static final DeferredRegister<AttachmentType<?>> DATA =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    static final Supplier<AttachmentType<String>> SIGN = DATA.register("sign", () ->
            AttachmentType.builder(() -> "").sync((holder,viewer) -> holder != viewer, ByteBufCodecs.STRING_UTF8).build());

    public HandSeals(IEventBus bus) {
        DATA.register(bus);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, HandSeals::relay);
    }

    // The existing private cast bar stays private. Nearby observers only get the visible gesture.
    private static void relay(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Windup cast = p.getExistingDataOrNull(Windup.ACTIVE);
        String old = p.getExistingDataOrNull(SIGN);
        if (cast == null || "amaterasu".equals(cast.id()) || !p.isAlive()) {
            if (old != null) p.removeData(SIGN);
        } else if (!cast.id().equals(old)) p.setData(SIGN,cast.id());
    }

    public static boolean blocked(ServerPlayer player, String technique) {
        return !"amaterasu".equals(technique)
                && (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty());
    }

    public static void explain(ServerPlayer player, boolean interrupted) {
        boolean main = !player.getMainHandItem().isEmpty();
        boolean off = !player.getOffhandItem().isEmpty();
        String occupied = main && off ? "双手" : main ? "主手" : "副手";
        String text = interrupted ? "结印中断，请保持双手空着" : "请先腾出" + occupied + "再结印";
        JutsuService.message(player, text, ChatFormatting.GOLD);
    }
}
