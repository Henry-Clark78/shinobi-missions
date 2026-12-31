package dev.shinobi.abilities.client;

import dev.shinobi.abilities.Abilities;
import dev.shinobi.abilities.Windup;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import shinobi.jutsu.ClientJutsu;

@EventBusSubscriber(modid = Abilities.ID, value = Dist.CLIENT)
public final class CastBar {
    private static Windup current;
    private static float started;

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Windup cast = mc.player.getExistingDataOrNull(Windup.ACTIVE);
        float now = mc.player.tickCount + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (cast != current) {
            current = cast;
            started = now;
        }
        if (cast == null || mc.screen != null || mc.options.hideGui || !mc.player.isAlive()
                || mc.player.isSpectator()) return;
        float elapsed = Math.max(0, now - started);
        if (elapsed >= cast.duration()) return;
        int tenths = Mth.ceil((cast.duration() - elapsed) / 2);
        String label = ClientJutsu.nameOf(cast.id());
        String time = tenths / 10 + "." + tenths % 10 + "秒";
        var gui = event.getGuiGraphics();
        int width = Math.max(90, mc.font.width(label) + mc.font.width(time) + 12);
        int left = (gui.guiWidth() - width) / 2;
        int y = gui.guiHeight() / 2 + 29;
        gui.fill(left - 3, y - 13, left + width + 3, y + 6, 0xA00B131B);
        gui.drawString(mc.font, label, left, y - 11, 0xFFFFF1D3);
        gui.drawString(mc.font, time, left + width - mc.font.width(time), y - 11, 0xFFABF6E6);
        gui.fill(left - 1, y - 1, left + width + 1, y + 4, 0xFF101519);
        gui.fill(left, y, left + width, y + 3, 0xFF45565A);
        int tip = left + Math.round((width - 1) * elapsed / cast.duration());
        gui.fill(left, y, tip, y + 3, 0xFF49C2B1);
        gui.fill(tip, y - 1, tip + 1, y + 4, 0xFFFFF2C6);
    }
}
