package dev.shinobi.accessories.client;

import dev.shinobi.accessories.Accessories;
import dev.shinobi.accessories.OpenAccessories;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Accessories.ID, value = Dist.CLIENT)
public final class InventoryTab extends Button {
    private final AbstractContainerScreen<?> parent;
    private final boolean creative;
    private int blockedButton = -1;
    private final Tooltip info;
    private final Tooltip held = Tooltip.create(Component.translatable("slot.shinobi_accessories.held"));

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(Accessories.MENU.get(), AccessoryScreen::new);
    }

    @SubscribeEvent
    public static void tab(ScreenEvent.Init.Post event) {
        if ((event.getScreen() instanceof InventoryScreen || event.getScreen() instanceof CreativeModeInventoryScreen)
                && Minecraft.getInstance().player != null && !Minecraft.getInstance().player.isSpectator()) {
            event.addListener(new InventoryTab((AbstractContainerScreen<?>)event.getScreen()));
        }
    }

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        if (Accessories.accepts(event.getItemStack())) {
            event.getToolTip().add(Component.translatable("tooltip.shinobi_accessories.eye")
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    private InventoryTab(AbstractContainerScreen<?> parent) {
        super(0, 0, 44, 18, Component.translatable("button.shinobi_accessories.open"), button -> {
            if (parent.getMenu().getCarried().isEmpty()) PacketDistributor.sendToServer(new OpenAccessories());
        }, DEFAULT_NARRATION);
        this.parent = parent;
        creative = parent instanceof CreativeModeInventoryScreen;
        var item = Accessories.equipped(Minecraft.getInstance().player);
        info = Tooltip.create(Component.translatable("slot.shinobi_accessories.eye").append(" · ")
                .append(item.isEmpty() ? Component.translatable("slot.shinobi_accessories.empty") : item.getHoverName()));
        setTooltip(info);
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (isMouseOver(mouseX, mouseY) && !parent.getMenu().getCarried().isEmpty()) {
            blockedButton = button;
            return true;
        }
        blockedButton = -1;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    // Vanilla handles releases outside the container separately, even when
    // the widget consumed the press. Do not throw the carried stack.
    @SubscribeEvent
    public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (!(event.getScreen() instanceof InventoryScreen || event.getScreen() instanceof CreativeModeInventoryScreen)) return;
        for (var child : event.getScreen().children()) {
            if (child instanceof InventoryTab tab && tab.blockedButton == event.getButton()) {
                tab.blockedButton = -1;
                event.setCanceled(true);
                return;
            }
        }
    }

    // Follow recipe-book movement and leave the existing ability button clear.
    @Override public int getX() {
        return parent.getGuiLeft() + parent.getXSize() + (creative ? 3 : -93);
    }
    @Override public int getY() {
        return parent.getGuiTop() - (creative ? 44 : 19);
    }

    @Override protected void renderWidget(GuiGraphics gui, int mouseX, int mouseY, float partial) {
        int x = getX(), y = getY();
        boolean free = parent.getMenu().getCarried().isEmpty();
        boolean hover = free && isHoveredOrFocused();
        setTooltip(free ? info : held);
        gui.fill(x, y, x + width, y + height, 0xff15171d);
        gui.fill(x + 1, y + 1, x + width - 1, y + height - 1, hover ? 0xffffdb93 : 0xffb19a71);
        gui.fill(x + 2, y + 2, x + width - 2, y + height - 2, hover ? 0xff305057 : 0xff192b33);
        drawEye(gui, x + 10, y + 9, 0xffffe5c3, 0xffed5147);
        gui.drawString(Minecraft.getInstance().font, getMessage(), x + 19, y + 5, free ? 0xfffff3d6 : 0xff988e81, false);
    }

    static void drawEye(GuiGraphics gui, int x, int y, int lid, int iris) {
        for (int i = -6; i <= 6; i++) {
            int d = Math.abs(i);
            int h = d < 3 ? 3 : d < 5 ? 2 : 6 - d;
            gui.fill(x+i, y-h, x+i+1, y-h+1, lid);
            gui.fill(x+i, y+h, x+i+1, y+h+1, lid);
        }
        gui.fill(x-1, y-2, x+2, y+3, iris);
        gui.fill(x-2, y-1, x+3, y+2, iris);
        gui.fill(x, y-1, x+1, y+2, 0xff171820);
    }
}
