package dev.shinobi.fire.client;

import dev.shinobi.fire.FireStyle;
import dev.shinobi.fire.PhoenixFire;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import shinobi.jutsu.ClientJutsu;

@EventBusSubscriber(modid = FireStyle.ID, value = Dist.CLIENT)
public final class FireClient {
    private static final ResourceLocation ICON =
            ResourceLocation.fromNamespaceAndPath(FireStyle.ID, "textures/gui/phoenix_fire.png");

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FireStyle.SPARK.get(), PhoenixRenderer::new);
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;
        boolean selected = FireStyle.PHOENIX.equals(ClientJutsu.selectedId());
        int slot = selected ? ClientJutsu.selected() : -1;
        for (int i = 0; i < 5 && slot < 0; i++) if (FireStyle.PHOENIX.equals(ClientJutsu.slot(i))) slot = i;
        if (slot < 0) return;
        var gui = event.getGuiGraphics();
        // The upstream HUD lays out three fixed icons and Amaterasu draws the fourth.
        int x = Math.max(0, gui.guiWidth() / 2 - 97) + 197;
        int y = gui.guiHeight() - 57;
        int remaining = ClientJutsu.cooldown(slot);
        gui.fill(x, y, x+22, y+22, selected ? 0xFF8A38DD : 0xFF3E3942);
        gui.fill(x+2, y+2, x+20, y+20, 0xFF08070B);
        gui.blit(ICON, x+2, y+2, 18, 18, 0f, 0f, 32, 32, 32, 32);
        if (remaining > 0) {
            int pixels = Mth.clamp(Mth.ceil(18f * remaining / PhoenixFire.COOLDOWN), 1, 18);
            gui.fill(x+2, y+20-pixels, x+20, y+20, 0xA2080410);
            gui.drawCenteredString(mc.font, Integer.toString((remaining+19)/20), x+11, y+7, 0xFFFFF0EB);
        }
    }
}
