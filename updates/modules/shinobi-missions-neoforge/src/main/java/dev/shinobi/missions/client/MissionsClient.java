package dev.shinobi.missions.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.shinobi.missions.ShinobiMissions;
import dev.shinobi.missions.network.BoardPayload;
import dev.shinobi.missions.network.MissionRequest;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class MissionsClient {
    static final KeyMapping SCROLL = new KeyMapping("key.shinobi_missions.scroll",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.category.shinobi_missions.missions");

    private MissionsClient() {}

    @EventBusSubscriber(modid = ShinobiMissions.ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class KeyRegistration {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(SCROLL);
        }
    }

    @EventBusSubscriber(modid = ShinobiMissions.ID, value = Dist.CLIENT)
    public static final class TickHandler {
        @SubscribeEvent
        public static void tick(ClientTickEvent.Post event) {
            var client = Minecraft.getInstance();
            while (SCROLL.consumeClick()) {
                if (client.player == null || client.screen != null) continue;
                if (canSend()) {
                    PacketDistributor.sendToServer(MissionRequest.open());
                } else {
                    client.player.displayClientMessage(Component.literal("此服务器未启用忍者任务。"), true);
                }
            }
        }
    }

    static boolean canSend() {
        var listener = Minecraft.getInstance().getConnection();
        return listener != null && listener.hasChannel(MissionRequest.ID.id());
    }

    public static void receive(BoardPayload board) {
        var client = Minecraft.getInstance();
        if (client.screen instanceof MissionScreen screen) {
            screen.update(board);
        } else if (board.open() && (client.screen == null || client.screen instanceof ChatScreen)) {
            client.setScreen(new MissionScreen(board));
        }
    }
}
