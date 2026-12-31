package dev.shinobi.missions.client;

import dev.shinobi.missions.ShinobiMissions;
import dev.shinobi.missions.model.ActiveMission;
import dev.shinobi.missions.model.MissionTerms;
import dev.shinobi.missions.model.MissionOption;
import dev.shinobi.missions.model.Rank;
import dev.shinobi.missions.network.BoardPayload;
import dev.shinobi.missions.network.MissionRequest;
import dev.shinobi.missions.network.MissionRequest.Action;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;

import java.util.Locale;

import static dev.shinobi.missions.client.ScrollStyle.*;

/** The texture fills one 300 x 200 GUI rectangle. All text and controls are drawn separately. */
public final class MissionScreen extends Screen {
    private static final ResourceLocation BACKGROUND = ShinobiMissions.id("textures/gui/mission_scroll.png");
    private static final int WIDTH = 300, HEIGHT = 200;
    private static final int DETAILS = 123, RIGHT = 279, COLUMN = RIGHT - DETAILS;

    private BoardPayload board;
    private Rank selected;
    private int slot; // zero shows the selected rank’s list
    private int left, top;
    private boolean confirming;
    private boolean pending;
    private String feedback;
    private int feedbackTicks;

    public MissionScreen(BoardPayload board) {
        super(Component.literal("忍者任务卷轴"));
        this.board = board;
        selected = board.log().active().map(ActiveMission::rank).orElse(Rank.D);
        slot = board.log().active().map(ActiveMission::slot).orElse(0);
    }

    void update(BoardPayload next) {
        var previous = board.log().active();
        board = next;
        if (previous.isPresent() && next.log().active().isEmpty()) {
            var old = previous.get();
            feedback = old.ready() ? "已交付 经验 +" + old.terms().experience() + " 积分 +" + old.terms().points()
                    : "任务已放弃，可重新接取。";
            feedbackTicks = 70;
        }
        pending = false;
        confirming = false;
        rebuildWidgets();
    }

    @Override
    public void tick() {
        if (feedbackTicks > 0) feedbackTicks--;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        addRenderableWidget(new ScrollButton(left + 264, top + 20, 16, 16, "关闭", this::onClose,
                this::drawClose));
        for (Rank rank : Rank.values()) {
            addRenderableWidget(new ScrollButton(left + 20, top + 48 + rank.ordinal() * 26, 85, 22,
                    rank.label(), () -> select(rank), (draw, button) -> drawRank(draw, button, rank)));
        }
        var active = board.log().active();
        if (slot == 0) {
            for (int i = 1; i <= MissionOption.COUNT; i++) {
                int index = i;
                String id = MissionOption.id(selected, index);
                addRenderableWidget(new ScrollButton(left + DETAILS, top + 48 + (index - 1) * 26, COLUMN, 22,
                        id, () -> show(selected, index), (draw, button) -> drawOption(draw, button, index)));
            }
            return;
        }
        addRenderableWidget(new ScrollButton(left + DETAILS, top + 46, 48, 15, "返回列表",
                () -> select(selected), (draw, button) -> centered(draw, "< 列表", button.getX() + 20,
                button.getY() + 3, button.isHoveredOrFocused() ? RED : SOFT_INK)));
        if (active.isEmpty()) {
            action(0, COLUMN, "接取任务", RED, () -> send(Action.ACCEPT));
        } else if (active.get().rank() != selected || active.get().slot() != slot) {
            action(0, COLUMN, "查看当前任务", INK, () -> show(active.get().rank(), active.get().slot()));
        } else if (active.get().ready()) {
            action(0, COLUMN, "交付领奖", TEAL, () -> send(Action.CLAIM));
        } else if (confirming) {
            action(0, 74, "保留任务", INK, () -> confirm(false));
            action(82, 74, "确认放弃", RED, () -> send(Action.ABANDON));
        } else {
            action(0, 74, "放弃任务", SOFT_INK, () -> confirm(true));
            action(82, 74, "继续执行", TEAL, this::onClose);
        }
    }

    private void select(Rank rank) {
        show(rank, 0);
    }

    private void show(Rank rank, int index) {
        if (pending) return;
        selected = rank;
        slot = index;
        feedbackTicks = 0;
        confirm(false);
    }

    private void confirm(boolean value) {
        confirming = value;
        rebuildWidgets();
    }

    private void send(Action action) {
        if (pending || !MissionsClient.canSend()) return;
        pending = true;
        feedbackTicks = 0;
        PacketDistributor.sendToServer(MissionRequest.forRank(action, selected, slot));
    }

    private void action(int offset, int width, String label, int color, Runnable callback) {
        addRenderableWidget(new ScrollButton(left + DETAILS + offset, top + 150, width, 22, label,
                () -> { if (!pending) callback.run(); }, (draw, button) -> {
            int x = button.getX(), y = button.getY();
            boolean hovered = button.isHoveredOrFocused() && !pending;
            clippedBox(draw, x, y + 1, width, 22, 0xFF3B241B);
            clippedBox(draw, x, y, width, 22, pending ? SOFT_INK : color);
            if (hovered) clippedBox(draw, x, y, width, 22, 0x30FFE396);
            draw.renderOutline(x + 2, y + 2, width - 4, 18, hovered ? 0xFFFFE29F : 0x84F4D498);
            centered(draw, label, x + width / 2, y + 7, PAPER);
        }));
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE && confirming) {
            confirm(false);
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && slot != 0) {
            select(selected);
            return true;
        }
        if (MissionsClient.SCROLL.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics draw, int mouseX, int mouseY, float deltaTicks) {
        draw.blit(BACKGROUND, left, top, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
        drawHeader(draw);
        if (slot != 0) drawDetails(draw);
        super.render(draw, mouseX, mouseY, deltaTicks);
    }

    private void drawHeader(GuiGraphics draw) {
        clippedBox(draw, left + 20, top + 20, 16, 16, RED);
        draw.renderOutline(left + 21, top + 21, 14, 14, 0xD8F8D3A6);
        centered(draw, "忍", left + 28, top + 24, PAPER);
        draw.drawString(font, Component.literal("任务卷轴").withStyle(ChatFormatting.BOLD),
                left + 42, top + 24, INK, false);
        rightAligned(draw, "已交付 " + shortCount(board.log().completed()), 175, 24, SOFT_INK);
        draw.fill(left + 182, top + 23, left + 183, top + 33, RULE);
        rightAligned(draw, "任务积分 " + shortCount(board.log().points()), 256, 24, RED);
        draw.fill(left + 20, top + 41, left + RIGHT, top + 42, RULE);
        draw.fill(left + 113, top + 49, left + 114, top + 174, RULE);
    }

    private void drawOption(GuiGraphics draw, ScrollButton button, int index) {
        int x = button.getX(), y = button.getY();
        var active = board.log().active().filter(a -> a.rank() == selected && a.slot() == index);
        var option = active.map(ActiveMission::option).orElseGet(() -> board.catalog().option(selected, index));
        boolean current = active.isPresent();
        int color = rankColor(selected);
        clippedBox(draw, x, y, COLUMN, 22, button.isHoveredOrFocused() ? 0x64C99657 : 0x90FFF4D9);
        if (current || button.isHoveredOrFocused()) draw.renderOutline(x, y, COLUMN, 22, color);
        clippedBox(draw, x + 3, y + 3, 26, 16, color);
        centered(draw, MissionOption.id(selected, index), x + 16, y + 7, PAPER);
        draw.drawString(font, option.name(), x + 34, y + 7, INK, false);
        String hint = current ? (active.get().ready() ? "可交付" : "执行中")
                : option.target().equals("待定") ? "目标待定" : "详情";
        rightAligned(draw, hint, RIGHT - 13, y - top + 7, current ? RED : SOFT_INK);
        draw.drawString(font, ">", x + COLUMN - 9, y + 7, color, false);
    }

    private void drawDetails(GuiGraphics draw) {
        var current = board.log().active().filter(mission -> mission.rank() == selected && mission.slot() == slot);
        MissionTerms terms = current.map(ActiveMission::terms).orElseGet(() -> board.catalog().get(selected));
        int kills = current.map(ActiveMission::progress).orElse(0);
        boolean ready = current.map(ActiveMission::ready).orElse(false);
        int x = left + DETAILS;
        draw.drawString(font, Component.literal(MissionOption.id(selected, slot)).withStyle(ChatFormatting.BOLD),
                x + 60, top + 49, INK, false);
        String state = current.isPresent() ? (ready ? "可交付" : "执行中")
                : board.log().active().isPresent() ? "预览" : "可接取";
        int stateColor = ready ? TEAL : rankColor(selected);
        draw.renderOutline(left + RIGHT - 38, top + 46, 38, 15, stateColor);
        centered(draw, state, left + RIGHT - 19, top + 49, stateColor);
        var option = current.map(ActiveMission::option).orElseGet(() -> board.catalog().option(selected, slot));
        draw.drawString(font, "名称  " + option.name(), x, top + 64, INK, false);
        String description = "目标  " + option.target();
        int descriptionColor = SOFT_INK;
        if (confirming) {
            description = "放弃后，本次击杀进度将清零。";
            descriptionColor = RED;
        } else if (feedbackTicks > 0) {
            description = feedback;
            descriptionColor = TEAL;
        }
        draw.drawString(font, description, x, top + 77, descriptionColor, false);
        draw.drawString(font, "测试进度 · 击杀", x, top + 93, INK, false);
        rightAligned(draw, kills + " / " + terms.kills(), RIGHT, 93, ready ? TEAL : RED);
        progressBar(draw, x, top + 106, COLUMN, kills, terms.kills());
        diamond(draw, x + 4, top + 129, 4, TEAL);
        diamond(draw, x + 4, top + 129, 1, 0xFFB5DA87);
        draw.drawString(font, "经验 +" + terms.experience(), x + 13, top + 125, TEAL, false);
        diamond(draw, x + 85, top + 129, 4, 0xFF975016);
        diamond(draw, x + 85, top + 129, 1, 0xFFFFDF76);
        draw.drawString(font, "积分 +" + terms.points(), x + 94, top + 125, INK, false);
    }

    private void drawRank(GuiGraphics draw, ScrollButton button, Rank rank) {
        int x = button.getX(), y = button.getY();
        boolean chosen = rank == selected;
        boolean hovered = button.isHoveredOrFocused();
        clippedBox(draw, x, y, button.getWidth(), button.getHeight(),
                chosen ? INK : hovered ? 0x55A06935 : 0x50FFF6E3);
        clippedBox(draw, x + 4, y + 3, 17, 16, rankColor(rank));
        centered(draw, rank.name(), x + 13, y + 7, PAPER);
        draw.drawString(font, "级任务", x + 27, y + 7, chosen ? PAPER : INK, false);
        if (board.log().active().filter(active -> active.rank() == rank).isPresent()) {
            diamond(draw, x + 76, y + 11, 4, chosen ? 0xFFF8CB70 : RED);
            diamond(draw, x + 76, y + 11, 1, chosen ? INK : PAPER);
        } else if (chosen) {
            for (int i = 0; i < 3; i++) {
                draw.fill(x + 75 + i, y + 8 + i, x + 76 + i, y + 13 - i, 0xFFF4D39F);
            }
        }
        if (hovered) draw.renderOutline(x, y, button.getWidth(), button.getHeight(),
                chosen ? 0xFFDBAD62 : rankColor(rank));
    }

    private void drawClose(GuiGraphics draw, ScrollButton button) {
        int color = button.isHoveredOrFocused() ? RED : INK;
        for (int i = 0; i < 7; i++) {
            int x = button.getX() + 4 + i;
            int y = button.getY() + 4;
            draw.fill(x, y + i, x + 2, y + i + 2, color);
            draw.fill(x, y + 6 - i, x + 2, y + 8 - i, color);
        }
        if (button.isHoveredOrFocused()) draw.renderOutline(button.getX(), button.getY(), 16, 16, color);
    }

    private void centered(GuiGraphics draw, String text, int x, int y, int color) {
        draw.drawString(font, text, x - font.width(text) / 2, y, color, false);
    }

    private void rightAligned(GuiGraphics draw, String text, int x, int y, int color) {
        draw.drawString(font, text, left + x - font.width(text), top + y, color, false);
    }

    private static String shortCount(long count) {
        if (count < 100_000) return Long.toString(count);
        if (count < 100_000_000) return count / 10_000 + "万";
        if (count < 1_000_000_000_000L) return count / 100_000_000 + "亿";
        return String.format(Locale.ROOT, "%.0e", (double) count);
    }
}
