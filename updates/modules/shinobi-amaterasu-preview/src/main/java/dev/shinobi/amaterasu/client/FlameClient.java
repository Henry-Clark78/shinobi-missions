package dev.shinobi.amaterasu.client;

import dev.shinobi.amaterasu.AmaterasuMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import shinobi.jutsu.ClientJutsu;
import shinobi.jutsu.JutsuRegistry;

@EventBusSubscriber(modid = AmaterasuMod.ID, value = Dist.CLIENT)
public final class FlameClient {
    @SubscribeEvent
    public static void sprites(net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent event) {
        FireSprites.register(event);
    }
    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AmaterasuMod.FLAME.get(), BlackFlameRenderer::new);
    }

    @SubscribeEvent
    public static void overlay(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;
        GuiGraphics gui = event.getGuiGraphics();
        boolean selected = AmaterasuMod.TECHNIQUE.equals(ClientJutsu.selectedId());
        for (int slot = 0; slot < 5; slot++) {
            if (AmaterasuMod.TECHNIQUE.equals(ClientJutsu.slot(slot))) {
                drawIcon(gui, selected, ClientJutsu.cooldown(slot));
                break;
            }
        }
        if (!selected || mc.screen != null) return;
        int x = gui.guiWidth() / 2;
        int y = gui.guiHeight() / 2;
        float time = EyeStrain.elapsed(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (time >= 0 && time < AmaterasuMod.WINDUP_TICKS) {
            float t = time / AmaterasuMod.WINDUP_TICKS;
            int gap = 5 + Math.round(15 * (1 - t) * (1 - t));
            int alpha = (int)(255 * Mth.clamp(Math.min(time / 2, AmaterasuMod.WINDUP_TICKS - time), 0, 1));
            for (int sign = -1; sign <= 1; sign += 2) {
                for (int i = -4; i <= 4; i++) {
                    int u = x + sign * (gap + Math.abs(i));
                    gui.fill(u - 1, y + i, u + 2, y + i + 1, (alpha << 24) | 0x260A18);
                    gui.fill(u, y + i, u + 1, y + i + 1, (alpha << 24) | 0xFF4355);
                }
            }
        }
    }

    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(
            AmaterasuMod.ID, "textures/gui/amaterasu.png");

    // Preview pixel study of the supplied flame, sampled by hand for the 16 px skill slot.
    private static final String[] GLYPH = {
            "eeeffffffffffeee",
            "eoototoooottoooe",
            "eototoo.oot.oote",
            "eoot.ox.oto..toe",
            "eotoooxx.txo.ooe",
            "etoo.xxx.xot.oee",
            "eot.xx#xx.ototoe",
            "eoo.xx###xxt.ooe",
            "eto.x#####x.t.oe",
            "eo.x#######x.oee",
            "e.x#########xxoe",
            "e.xx##########.e",
            "eoo.x########xoe",
            "eoo.o.x####xooee",
            "eooeooo.xxx.ooee",
            "eeeeeeeeeeeeeeee"
    };

    private static void drawIcon(GuiGraphics gui, boolean selected, int remaining) {
        int x = Math.max(0, gui.guiWidth() / 2 - 97) + 168;
        int y = gui.guiHeight() - 57;
        gui.fill(x, y, x + 22, y + 22, selected ? 0xFF8A38DD : 0xFF3E3942);
        gui.fill(x + 2, y + 2, x + 20, y + 20, 0xFF08070B);
        if (Minecraft.getInstance().getResourceManager().getResource(ICON).isPresent()) {
            // Sample the whole texture, regardless of the source PNG dimensions.
            gui.blit(ICON, x + 2, y + 2, 18, 18, 0f, 0f, 1, 1, 1, 1);
        } else {
            drawFallbackIcon(gui, x, y);
        }
        if (remaining > 0) {
            int duration = JutsuRegistry.get(AmaterasuMod.TECHNIQUE).cooldownTicks();
            int pixels = Math.min(18, Mth.ceil(18f * remaining / duration));
            gui.fill(x + 2, y + 20 - pixels, x + 20, y + 20, 0xA2080410);
            gui.drawCenteredString(Minecraft.getInstance().font, Integer.toString((remaining + 19) / 20),
                    x + 11, y + 7, 0xFFFFF0EB);
        }
    }

    private static void drawFallbackIcon(GuiGraphics gui, int x, int y) {
        for (int row = 0; row < GLYPH.length; row++) {
            String line = GLYPH[row];
            for (int col = 0; col < line.length(); col++) {
                int color = switch (line.charAt(col)) {
                    case 'e' -> 0xFFCB4D09;
                    case 'f' -> 0xFFFEAE27;
                    case 'o' -> 0xFFEF7404;
                    case 't' -> 0xFFFF930F;
                    case '.' -> 0xFF8C380D;
                    case 'x' -> 0xFF201329;
                    case '#' -> 0xFF0B0811;
                    default -> 0;
                };
                if (color != 0) gui.fill(x + 3 + col, y + 3 + row, x + 4 + col, y + 4 + row, color);
            }
        }
    }
}
