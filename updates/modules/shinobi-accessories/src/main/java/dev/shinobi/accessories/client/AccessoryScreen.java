package dev.shinobi.accessories.client;

import dev.shinobi.accessories.Accessories;
import dev.shinobi.accessories.AccessoryMenu;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class AccessoryScreen extends AbstractContainerScreen<AccessoryMenu> {
    private static final int INK = 0xff101219, GOLD = 0xffddbd84, IVORY = 0xfffff0d1;

    public AccessoryScreen(AccessoryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 184;
        imageHeight = 188;
    }

    @Override protected void init() {
        super.init();
        var back = new Button(leftPos + 159, topPos + 9, 16, 16,
                Component.translatable("button.shinobi_accessories.back"), b -> returnToInventory(), supplier -> supplier.get()) {
            @Override protected void renderWidget(GuiGraphics gui, int mx, int my, float partial) {
                int c = isHoveredOrFocused() ? 0xffffe4ae : 0xffbc9c6d;
                int x = getX(), y = getY();
                gui.renderOutline(x, y, width, height, c);
                gui.fill(x+4, y+7, x+12, y+9, c);
                for (int i=0; i<4; i++) {
                    gui.fill(x+4+i, y+7-i, x+6+i, y+8-i, c);
                    gui.fill(x+4+i, y+8+i, x+6+i, y+9+i, c);
                }
            }
        };
        back.setTooltip(Tooltip.create(back.getMessage()));
        addRenderableWidget(back);
    }

    private void returnToInventory() {
        var player = minecraft.player;
        if (player == null) return;
        player.closeContainer();
        minecraft.setScreen(new InventoryScreen(player));
    }

    @Override public void render(GuiGraphics gui, int mouseX, int mouseY, float partial) {
        super.render(gui, mouseX, mouseY, partial);
        if (hoveredSlot == menu.getSlot(0) && !menu.getCarried().isEmpty()) {
            if (!Accessories.accepts(menu.getCarried())) {
                gui.renderTooltip(font, Component.translatable("slot.shinobi_accessories.invalid")
                        .withStyle(ChatFormatting.RED), mouseX, mouseY);
            }
        } else if (hoveredSlot == menu.getSlot(0) && menu.eye().isEmpty()) {
            gui.renderComponentTooltip(font, List.of(Component.translatable("slot.shinobi_accessories.hint"),
                    Component.translatable("slot.shinobi_accessories.shift").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        } else renderTooltip(gui, mouseX, mouseY);
    }

    @Override protected void renderLabels(GuiGraphics gui, int mouseX, int mouseY) {
        gui.drawString(font, title, 76, 13, GOLD, false);
        gui.drawString(font, Component.translatable("slot.shinobi_accessories.eye"), 112, 45, IVORY, false);
        var eye = menu.eye();
        Component name = eye.isEmpty() ? Component.translatable("slot.shinobi_accessories.empty") : eye.getHoverName();
        gui.drawString(font, font.substrByWidth(name, 61).getString(), 112, 60,
                eye.isEmpty() ? 0xff9eacaf : 0xffffbe87, false);
        gui.drawString(font, playerInventoryTitle, 11, 88, IVORY, false);
    }

    @Override protected void renderBg(GuiGraphics gui, float partial, int mouseX, int mouseY) {
        gui.pose().pushPose();
        gui.pose().translate(leftPos, topPos, 0);
        gui.fill(2, 3, imageWidth + 2, imageHeight + 3, 0x80000000);
        gui.fill(0, 0, imageWidth, imageHeight, INK);
        gui.renderOutline(1, 1, imageWidth - 2, imageHeight - 2, GOLD);
        gui.fillGradient(3, 3, imageWidth - 3, imageHeight - 3, 0xff20363d, 0xff101b26);
        // Parchment portrait, matching the ability chart.
        gui.fillGradient(8, 8, 67, 82, 0xffffefcf, 0xffcfad7d);
        gui.renderOutline(7, 7, 61, 76, 0xff9f8053);
        gui.fill(22, 74, 53, 76, 0x42291b14);
        gui.fill(26, 73, 49, 77, 0x33291b14);
        gui.fill(76, 29, 175, 30, 0xff826e51);
        gui.fill(76, 28, 91, 30, 0xffd55845);
        gui.fill(76, 36, 175, 78, 0xff13242c);
        gui.renderOutline(76, 36, 99, 42, 0xff46575a);
        gui.fill(106, 42, 107, 72, 0xff46575a);
        gui.fill(15 + font.width(playerInventoryTitle), 92, 173, 93, 0xff5f6358);
        gui.fill(10, 158, 174, 159, 0xff75674f);
        for (var slot : menu.slots) {
            int x = slot.x, y = slot.y;
            if (slot.index == 0) {
                boolean invalid = !menu.getCarried().isEmpty() && !Accessories.accepts(menu.getCarried());
                int rim = invalid ? 0xffbc493c : menu.eye().isEmpty() ? 0xff887b64 : GOLD;
                gui.fill(x-3, y-3, x+19, y+19, INK);
                gui.renderOutline(x-3, y-3, 22, 22, rim);
                gui.fill(x-1, y-1, x+17, y+17, menu.eye().isEmpty() ? 0xff32434b : 0xff61403a);
                if (menu.eye().isEmpty()) InventoryTab.drawEye(gui, x+8, y+8, 0xff95a9aa, 0xff95a9aa);
            } else {
                gui.fill(x-1, y-1, x+17, y+17, INK);
                gui.fill(x, y, x+17, y+17, 0xff819090);
                gui.fill(x, y, x+16, y+16, slot.index < 28 ? 0xff46555d : 0xff53666b);
            }
        }
        gui.pose().popPose();
        InventoryScreen.renderEntityInInventoryFollowsMouse(gui, leftPos+9, topPos+9, leftPos+66, topPos+81,
                30, .0625f, mouseX, mouseY, minecraft.player);
    }
}
