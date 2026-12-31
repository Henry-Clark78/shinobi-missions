package dev.shinobi.missions.client;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.function.BiConsumer;

final class ScrollButton extends ClickableWidget {
    private final Runnable action;
    private final BiConsumer<DrawContext, ScrollButton> painter;

    ScrollButton(int x, int y, int width, int height, String label, Runnable action,
                 BiConsumer<DrawContext, ScrollButton> painter) {
        super(x, y, width, height, Text.literal(label));
        this.action = action;
        this.painter = painter;
    }

    @Override
    protected void renderWidget(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        painter.accept(context, this);
    }

    @Override
    public void onClick(Click click, boolean doubled) {
        if (!doubled) action.run();
    }

    @Override
    public boolean keyPressed(KeyInput key) {
        if (!active || !visible || !key.isEnterOrSpace()) return false;
        action.run();
        return true;
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
