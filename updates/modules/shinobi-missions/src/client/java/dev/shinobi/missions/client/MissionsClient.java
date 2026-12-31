package dev.shinobi.missions.client;

import dev.shinobi.missions.ShinobiMissions;
import dev.shinobi.missions.network.BoardPayload;
import dev.shinobi.missions.network.MissionRequest;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class MissionsClient implements ClientModInitializer {
    static final KeyBinding SCROLL = new KeyBinding("key.shinobi_missions.scroll",
            InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, KeyBinding.Category.create(ShinobiMissions.id("missions")));

    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(SCROLL);
        ClientPlayNetworking.registerGlobalReceiver(BoardPayload.ID, (board, context) -> {
            var client = context.client();
            if (client.currentScreen instanceof MissionScreen screen) {
                screen.update(board);
            } else if (board.open() && (client.currentScreen == null || client.currentScreen instanceof ChatScreen)) {
                client.setScreen(new MissionScreen(board));
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (SCROLL.wasPressed()) {
                if (client.player == null || client.currentScreen != null) continue;
                if (ClientPlayNetworking.canSend(MissionRequest.ID)) {
                    ClientPlayNetworking.send(MissionRequest.open());
                } else {
                    client.player.sendMessage(Text.literal("此服务器未启用忍者任务。"), true);
                }
            }
        });
    }
}
