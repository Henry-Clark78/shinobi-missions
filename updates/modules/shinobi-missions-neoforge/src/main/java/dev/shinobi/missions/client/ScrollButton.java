package dev.shinobi.missions.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.network.chat.Component;

import java.util.function.BiConsumer;

final class ScrollButton extends AbstractWidget {
    private final Runnable action;
    private final BiConsumer<GuiGraphics, ScrollButton> painter;

    ScrollButton(int x, int y, int width, int height, String label, Runnable action,
                 BiConsumer<GuiGraphics, ScrollButton> painter) {
        super(x, y, width, height, Component.literal(label));
        this.action = action;
        this.painter = painter;
    }

    @Override
    protected void renderWidget(GuiGraphics context, int mouseX, int mouseY, float deltaTicks) {
        painter.accept(context, this);
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        action.run();
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (!active || !visible || !CommonInputs.selected(key)) return false;
        action.run();
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput builder) {
        defaultButtonNarrationText(builder);
    }
}
