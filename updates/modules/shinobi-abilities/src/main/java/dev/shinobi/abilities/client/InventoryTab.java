package dev.shinobi.abilities.client;

import dev.shinobi.abilities.Abilities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = Abilities.ID, value = Dist.CLIENT)
public final class InventoryTab {
    @SubscribeEvent
    public static void addButton(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen inventory) {
            event.addListener(new Tab(inventory, false));
        } else if (event.getScreen() instanceof CreativeModeInventoryScreen creative) {
            event.addListener(new Tab(creative, true));
        }
    }

    private static final class Tab extends Button {
        private final AbstractContainerScreen<?> parent;
        private final boolean creative;

        Tab(AbstractContainerScreen<?> parent, boolean creative) {
            super(0, 0, 44, 18, Component.literal("能力"),
                    button -> Minecraft.getInstance().pushGuiLayer(new AbilityScreen()), DEFAULT_NARRATION);
            this.parent = parent;
            this.creative = creative;
        }

        @Override public int getX() {
            int right = parent.getGuiLeft() + parent.getXSize();
            return creative ? right + 3 : right - width - 3;
        }

        @Override public int getY() {
            return parent.getGuiTop() - (creative ? 24 : 19);
        }

        @Override
        protected void renderWidget(GuiGraphics gui, int mouseX, int mouseY, float partial) {
            int x = getX();
            int y = getY();
            boolean hover = isHoveredOrFocused();
            gui.fill(x, y, x + width, y + height, 0xFF15171D);
            gui.fill(x + 1, y + 1, x + width - 1, y + height - 1, hover ? 0xFFFFDB93 : 0xFFB19A71);
            gui.fill(x + 2, y + 2, x + width - 2, y + height - 2, hover ? 0xFF305057 : 0xFF192B33);
            Radar.drawIcon(gui, x + 10, y + 9);
            gui.drawString(Minecraft.getInstance().font, getMessage(), x + 20, y + 5, 0xFFFFF3D6, false);
        }
    }
}
