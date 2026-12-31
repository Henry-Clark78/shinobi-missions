package dev.shinobi.abilities.mixin;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import shinobi.jutsu.ClientJutsu;
import shinobi.jutsu.JutsuHud;

@Mixin(value = JutsuHud.class, remap = false)
abstract class CooldownMixin {
    @Shadow @Final private static String[] IDS;
    @Shadow private static int findSlot(String id) { throw new AssertionError(); }

    @Inject(method = "render", at = @At("TAIL"))
    private static void abilities$countdown(RenderGuiEvent.Post event, CallbackInfo ci) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.options.hideGui || client.player.isSpectator()) return;
        var gui = event.getGuiGraphics();
        // SkillIcons 0.2.0 lays out 22 px icons 29 px apart, in HUD order.
        int firstCenter = Math.max(0, gui.guiWidth() / 2 - 97) + 81 + 11;
        for (int i = 0; i < IDS.length; i++) {
            int slot = findSlot(IDS[i]);
            if (slot < 0) continue;
            int ticks = ClientJutsu.cooldown(slot);
            if (ticks <= 0) continue;
            String seconds = Integer.toString(Math.ceilDiv(ticks, 20));
            int center = firstCenter + 29 * i;
            int y = gui.guiHeight() - 50;
            int pad = client.font.width(seconds) / 2 + 1;
            gui.fill(center - pad, y - 1, center + pad, y + 8, 0x9C100F14);
            gui.drawCenteredString(client.font, seconds, center, y, 0xFFFFF0EB);
        }
    }
}
