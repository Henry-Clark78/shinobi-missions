package dev.shinobi.clone.mixin;

import dev.shinobi.clone.Rules;
import dev.shinobi.motion.SummonContact;
import dev.shinobi.clone.Summons;
import dev.shinobi.clone.client.CloneClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import shinobi.core.ClientChakra;
import shinobi.jutsu.ClientJutsu;
import shinobi.jutsu.JutsuWheelScreen;

@Mixin(value = JutsuWheelScreen.class, remap = false)
abstract class WheelScreen {
    @Shadow private int hovered;

    @ModifyConstant(method = {"drawRing", "drawLabels", "sectorAt"},
            constant = @Constant(doubleValue = 2 * Math.PI / 5), require = 3, allow = 3)
    private double shadow$step(double old) { return 2 * Math.PI / Rules.SLOTS; }

    @ModifyConstant(method = "drawLabels", constant = @Constant(intValue = 5))
    private int shadow$labels(int old) { return Rules.SLOTS; }

    @ModifyConstant(method = "sectorIndex", constant = @Constant(intValue = 5))
    private static int shadow$sectors(int old) { return Rules.SLOTS; }

    @ModifyConstant(method = "render", constant = @Constant(intValue = 14), allow = 1)
    private int shadow$footer(int normal) {
        int height = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        return Math.clamp(height / 2 - 116, 3, normal);
    }

    @Inject(method = "drawHub", at = @At("HEAD"), cancellable = true)
    private void shadow$hub(GuiGraphics gui, int x, int y, CallbackInfo ci) {
        if (hovered < 0 || hovered >= Rules.SLOTS) return;
        boolean summon = SummonContact.ID.equals(ClientJutsu.slot(hovered));
        if (!summon && !Rules.TECHNIQUE.equals(ClientJutsu.slot(hovered))) return;
        var font = Minecraft.getInstance().font;
        int active = CloneClient.active();
        int cd = (ClientJutsu.cooldown(hovered) + 19) / 20;
        boolean ready = Rules.canAfford(ClientChakra.snapshot().current());
        // Keep the numbers readable over the world and the player's skin.
        for (int dy = -44; dy < 44; dy += 2) {
            int w = (int)Math.sqrt(44 * 44 - (dy+1) * (dy+1));
            gui.fill(x-w, y+dy, x+w, y+dy+2, 0xB70B1A29);
        }
        if (summon) {
            int seconds = CloneClient.wolfSeconds();
            gui.drawCenteredString(font,"通灵之术",x,y-22,0xFFF5FAFF);
            gui.drawCenteredString(font,"0 查克拉 · " + Summons.LIFE/20 + "秒",x,y-9,0xFF94E4FF);
            gui.drawCenteredString(font,cd > 0 ? "冷却 " + cd + "秒" : seconds > 0 ? "助战中 · " + seconds + "秒" : "就绪",
                    x,y+4,cd > 0 ? 0xFFFFCA80 : 0xFFAAF3CE);
            gui.drawCenteredString(font,seconds > 0 ? "潜行+施术送回" : "通灵狼助战",x,y+17,0xFFCFDCEB);
            ci.cancel();
            return;
        }
        gui.drawCenteredString(font, "影分身之术", x, y - 22, 0xFFF5FAFF);
        gui.drawCenteredString(font, Rules.COST + " 查克拉 · " + Rules.LIFE / 20 + "秒", x, y - 9,
                ready ? 0xFF94E4FF : 0xFFFF9C90);
        String status = cd > 0 ? "冷却 " + cd + "秒" : ready ? "就绪" : "不足";
        if (active > 0) status += " · 在场 " + active;
        gui.drawCenteredString(font, status, x, y + 4, cd > 0 ? 0xFFFFCA80 : ready ? 0xFFAAF3CE : 0xFFFF9C90);
        gui.drawCenteredString(font, active > 0 ? "潜行+施术收回" : "每次召唤 1 个", x, y + 17, 0xFFCFDCEB);
        ci.cancel();
    }
}
