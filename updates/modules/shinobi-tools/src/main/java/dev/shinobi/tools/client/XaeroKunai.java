package dev.shinobi.tools.client;

import dev.shinobi.tools.ThrownTool;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import xaero.common.HudMod;
import xaero.common.graphics.renderer.multitexture.MultiTextureRenderTypeRendererProvider;
import xaero.hud.minimap.element.render.MinimapElementReader;
import xaero.hud.minimap.element.render.MinimapElementRenderInfo;
import xaero.hud.minimap.element.render.MinimapElementRenderLocation;
import xaero.hud.minimap.element.render.MinimapElementRenderProvider;
import xaero.hud.minimap.element.render.MinimapElementRenderer;

/** Loaded only when Xaero's Minimap is present. No saved waypoints or shared waypoints. */
final class XaeroKunai extends MinimapElementRenderer<ThrownTool, Void> {
    static boolean install() {
        if (HudMod.INSTANCE == null || HudMod.INSTANCE.getMinimap() == null) return false;
        var handler = HudMod.INSTANCE.getMinimap().getOverMapRendererHandler();
        if (handler == null) return false;
        handler.add(new XaeroKunai());
        return true;
    }

    private XaeroKunai() {
        super(new Coordinates(), new Pins(), null);
    }

    @Override public boolean shouldRender(MinimapElementRenderLocation location) {
        return location == MinimapElementRenderLocation.OVER_MINIMAP && !RaijinClient.marks().isEmpty();
    }

    @Override public void preRender(MinimapElementRenderInfo info, BufferSource buffers,
                                    MultiTextureRenderTypeRendererProvider textures) {}

    @Override public void postRender(MinimapElementRenderInfo info, BufferSource buffers,
                                     MultiTextureRenderTypeRendererProvider textures) {}

    @Override public boolean renderElement(ThrownTool tool, boolean hovered, boolean clipped,
                                           double depth, float scale, double dx, double dy,
                                           MinimapElementRenderInfo info, GuiGraphics gui, BufferSource buffers) {
        // Xaero already applied minimap rotation, zoom, offsets and edge clamping.
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(0, 0, depth);
        boolean selected = RaijinClient.selected(tool);
        int size = selected ? 6 : 5;
        var pixels = new RaijinHud.Pixels(gui);
        pixels.diamond(size, 0xff201603);
        pixels.diamond(size - 1, 0xffffda27);
        pixels.diamond(size - 3, selected ? 0xfffffff4 : 0xff643300);
        pose.popPose();
        return true;
    }

    private static final class Pins extends MinimapElementRenderProvider<ThrownTool, Void> {
        private int index;
        @Override public void begin(MinimapElementRenderLocation l, Void v) { index = 0; }
        @Override public boolean hasNext(MinimapElementRenderLocation l, Void v) { return index < RaijinClient.marks().size(); }
        @Override public ThrownTool getNext(MinimapElementRenderLocation l, Void v) { return RaijinClient.marks().get(index++); }
        @Override public void end(MinimapElementRenderLocation l, Void v) {}
    }

    private static final class Coordinates extends MinimapElementReader<ThrownTool, Void> {
        @Override public double getRenderX(ThrownTool t, Void v, float f) { return Mth.lerp(f, t.xo, t.getX()); }
        @Override public double getRenderY(ThrownTool t, Void v, float f) { return Mth.lerp(f, t.yo, t.getY()); }
        @Override public double getRenderZ(ThrownTool t, Void v, float f) { return Mth.lerp(f, t.zo, t.getZ()); }
        @Override public boolean isHidden(ThrownTool t, Void v) { return t.isRemoved(); }
        @Override public boolean isInteractable(MinimapElementRenderLocation l, ThrownTool t) { return false; }
        @Override public int getInteractionBoxLeft(ThrownTool t, Void v, float f) { return 0; }
        @Override public int getInteractionBoxRight(ThrownTool t, Void v, float f) { return 0; }
        @Override public int getInteractionBoxTop(ThrownTool t, Void v, float f) { return 0; }
        @Override public int getInteractionBoxBottom(ThrownTool t, Void v, float f) { return 0; }
        @Override public int getRenderBoxLeft(ThrownTool t, Void v, float f) { return -6; }
        @Override public int getRenderBoxRight(ThrownTool t, Void v, float f) { return 6; }
        @Override public int getRenderBoxTop(ThrownTool t, Void v, float f) { return -6; }
        @Override public int getRenderBoxBottom(ThrownTool t, Void v, float f) { return 6; }
        @Override public int getLeftSideLength(ThrownTool t, Minecraft mc) { return 0; }
        @Override public String getMenuName(ThrownTool t) { return t.getName().getString(); }
        @Override public String getFilterName(ThrownTool t) { return "shinobi_tools:kunai"; }
        @Override public int getMenuTextFillLeftPadding(ThrownTool t) { return 0; }
        @Override public int getRightClickTitleBackgroundColor(ThrownTool t) { return 0; }
        @Override public boolean shouldScaleBoxWithOptionalScale() { return false; }
    }
}
