package dev.shinobi.abilities.client;

import dev.shinobi.abilities.Ability;
import dev.shinobi.abilities.Windup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import shinobi.core.ClientChakra;

public final class AbilityScreen extends Screen {
    private static final int WIDTH = 312;
    private static final int HEIGHT = 216;
    private static final int CX = 204;
    private static final int CY = HEIGHT / 2;
    private static final int INK = 0xFF382C25;
    private static final int RED = 0xFF943629;
    private int left;
    private int top;

    public AbilityScreen() {
        super(Component.literal("忍者能力图"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        addRenderableWidget(new Button(left + WIDTH - 22, top + 6, 16, 16,
                Component.literal("返回背包"), button -> onClose(), supplier -> supplier.get()) {
            @Override
            protected void renderWidget(GuiGraphics gui, int mouseX, int mouseY, float partial) {
                int border = isHoveredOrFocused() ? 0xFFFFD68A : 0xFFB99D70;
                gui.renderOutline(getX(), getY(), width, height, border);
                for (int i = 0; i < 8; i++) {
                    int x = getX() + 4 + i;
                    gui.fill(x, getY() + 4 + i, x + 1, getY() + 5 + i, border);
                    gui.fill(x, getY() + 11 - i, x + 1, getY() + 12 - i, border);
                }
            }
        });
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics gui, int mouseX, int mouseY, float partial) {
        if (minecraft.player == null) return;
        gui.fill(0, 0, width, height, 0xB8070B14);
        gui.pose().pushPose();
        gui.pose().translate(left, top, 0);
        gui.fill(2, 3, WIDTH + 2, HEIGHT + 3, 0x84000000);
        gui.fill(0, 0, WIDTH, HEIGHT, 0xFF120F10);
        gui.renderOutline(1, 1, WIDTH - 2, HEIGHT - 2, 0xFFDDC18B);
        gui.fillGradient(3, 3, WIDTH - 3, HEIGHT - 3, 0xFF1E3038, 0xFF0F1822);
        gui.fillGradient(3, 3, 97, HEIGHT - 3, 0xFFFFEFD0, 0xFFDCBF8F);
        gui.fill(97, 3, 99, HEIGHT - 3, 0xFF8E643C);
        gui.fill(99, 3, 100, HEIGHT - 3, 0xFFEBCD94);

        int selected = Radar.hit(mouseX - left - CX, mouseY - top - CY);
        profile(gui, minecraft.player, selected);
        Radar.draw(gui, font, minecraft.player, CX, CY, selected);
        gui.pose().popPose();
        // The vanilla scissor rectangle uses window coordinates, independent of the pose.
        InventoryScreen.renderEntityInInventoryFollowsMouse(gui, left + 7, top + 29, left + 94,
                top + 122, 41, 0.0625f, mouseX, mouseY, minecraft.player);
    }

    private void profile(GuiGraphics gui, Player player, int selected) {
        gui.fill(9, 10, 91, 28, RED);
        gui.renderOutline(10, 11, 80, 16, 0xFFD58960);
        Radar.centered(gui, font, "忍 者 能 力", 50, 19, 0xFFFFF2CE);
        gui.fill(15, 136, 85, 137, 0xFFB18C5E);
        gui.fill(20, 137, 80, 138, 0xFFF6DEAC);
        gui.fill(29, 115, 71, 119, 0x23532F18);
        String name = font.plainSubstrByWidth(player.getGameProfile().getName(), 84);
        Radar.centered(gui, font, name, 50, 127, INK);

        if (selected < 0) {
            var chakra = ClientChakra.snapshot();
            row(gui, 147, "生命", Radar.format(player.getHealth()) + "/" + Radar.format(player.getMaxHealth()));
            row(gui, 162, "攻击", Radar.format(player.getAttributeValue(Attributes.ATTACK_DAMAGE)));
            row(gui, 177, "查克拉", (int) chakra.current() + "/" + chakra.maximum());
            Radar.centered(gui, font, "指向属性查看加成", 50, 201, 0xFF69472F);
        } else {
            Ability ability = Ability.values()[selected];
            String title = Component.translatable(ability.attribute().value().getDescriptionId()).getString();
            Radar.centered(gui, font, title + "  " + Radar.format(ability.value(player)), 50, 150, RED);
            Radar.centered(gui, font, ability.effect, 50, 166, INK);
            String amount;
            if (ability == Ability.SEALS) {
                amount = Radar.format(Windup.BASE_TICKS / 20.0) + " 秒";
            } else {
                double bonus = ability.bonus(player);
                amount = (bonus > 0 ? "+" : "") + Radar.format(bonus);
                if (ability != Ability.STRENGTH) amount += "%";
            }
            Radar.centered(gui, font, amount, 50, 180, RED);
            String note = ability == Ability.SEALS
                    ? "土流壁 " + Radar.format(Windup.EARTH_WALL_TICKS / 20.0) + " 秒" : "相对初始值";
            Radar.centered(gui, font, note, 50, 201, 0xFF69472F);
        }
        gui.fill(12, 190, 88, 191, 0xFFB18C5E);
    }

    private void row(GuiGraphics gui, int y, String label, String amount) {
        gui.drawString(font, label, 10, y - 4, INK, false);
        int available = 90 - 14 - font.width(label);
        float scale = Math.min(1, (float) available / font.width(amount));
        gui.pose().pushPose();
        gui.pose().translate(90, y, 0);
        gui.pose().scale(scale, scale, 1);
        gui.drawString(font, amount, -font.width(amount), -4, RED, false);
        gui.pose().popPose();
    }
}
