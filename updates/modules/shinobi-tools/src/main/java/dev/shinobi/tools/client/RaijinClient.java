package dev.shinobi.tools.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import dev.shinobi.tools.FlyingRaijin;
import dev.shinobi.tools.NinjaTools;
import dev.shinobi.tools.MarkUpdate;
import dev.shinobi.tools.RaijinRequest;
import dev.shinobi.tools.ThrownTool;
import dev.shinobi.tools.ToolKind;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = NinjaTools.ID, value = Dist.CLIENT)
public final class RaijinClient {
    private static final KeyMapping WARP = new KeyMapping("key.shinobi_tools.raijin", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.category.shinobi_tools");
    private static final Set<Entity> tracked = new LinkedHashSet<>();
    private static final List<ThrownTool> marks = new ArrayList<>();
    private static final List<Seal> seals = new ArrayList<>();
    private static Aim target;
    private static boolean mapReady;
    private static int noTargetTicks;

    private RaijinClient() {}

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(WARP);
    }

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof ThrownTool tool
                && tool.kind() == ToolKind.KUNAI) tracked.add(tool);
    }

    public static void updateMark(MarkUpdate mark) {
        var world = Minecraft.getInstance().level;
        if (world == null || !(world.getEntity(mark.entityId()) instanceof LivingEntity entity)
                || !entity.getUUID().equals(mark.uuid())) return;
        if (mark.present()) tracked.add(entity);
        else forget(entity);
    }

    private static void forget(Entity entity) {
        if (!tracked.remove(entity)) return;
        if (entity instanceof ThrownTool knife) marks.remove(knife);
        else seals.removeIf(seal -> seal.entity == entity);
        if (target != null && target.entity == entity) target = null;
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) forget(event.getEntity());
    }

    public static boolean outlined(Entity entity) {
        if (!tracked.contains(entity) || !entity.isAlive() || entity.isSpectator()) return false;
        var player = Minecraft.getInstance().player;
        if (player == null || player.level() != entity.level() || player.isSpectator()) return false;
        return entity instanceof ThrownTool knife ? knife.embedded() && knife.markedBy(player)
                : entity instanceof LivingEntity;
    }

    private static boolean eligible(Entity entity) {
        if (!tracked.contains(entity)) return false;
        return entity instanceof ThrownTool knife ? knife.markedBy(Minecraft.getInstance().player) : outlined(entity);
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            noTargetTicks = 0;
            tracked.clear();
            seals.clear();
            marks.clear();
            target = null;
        }
    }

    // One action per physical press even with operating-system key repeat.
    @SubscribeEvent
    public static void key(InputEvent.Key event) {
        if (event.getAction() == GLFW.GLFW_REPEAT && WARP.matches(event.getKey(), event.getScanCode())) {
            WARP.consumeClick();
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.level != null && !mapReady) {
            try {
                mapReady = !ModList.get().isLoaded("xaerominimap") || XaeroKunai.install();
            } catch (LinkageError | RuntimeException e) {
                mapReady = true;
                LogUtils.getLogger().warn("Xaero minimap integration unavailable. Using the screen indicators.", e);
            }
        }
        if (noTargetTicks > 0) noTargetTicks--;
        while (WARP.consumeClick()) {
            if (!active(mc) || mc.screen != null) continue;
            if (target == null || !eligible(target.entity) || !FlyingRaijin.inSight(mc.player, target.entity)) {
                noTargetTicks = 25;
            } else {
                PacketDistributor.sendToServer(new RaijinRequest(target.entity.getId()));
            }
        }
    }

    private static boolean active(Minecraft mc) {
        return mc.level != null && mc.player != null && mc.player.isAlive() && !mc.player.isSpectator()
                && !mc.player.isSleeping() && mc.getCameraEntity() == mc.player;
    }

    record Aim(Entity entity, float x, float y) {}
    record Seal(LivingEntity entity, float x, float y) {}

    static List<ThrownTool> marks() {
        return marks;
    }

    static boolean selected(ThrownTool knife) {
        return target != null && target.entity == knife;
    }

    private static Vector4f projectPoint(RenderLevelStageEvent event, Vec3 world) {
        Vec3 delta = world.subtract(event.getCamera().getPosition());
        return new Vector4f((float)delta.x, (float)delta.y, (float)delta.z, 1)
                .mul(event.getModelViewMatrix()).mul(event.getProjectionMatrix());
    }

    private static boolean onScreen(Vector4f clip) {
        return clip.w > 0 && Math.abs(clip.x) <= clip.w && Math.abs(clip.y) <= clip.w
                && Math.abs(clip.z) <= clip.w;
    }

    // Match the interpolated model in this frame, including shoulder view,
    // zoom, camera bob and the arc of a knife between simulation ticks.
    @SubscribeEvent
    public static void project(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        marks.clear();
        seals.clear();
        target = null;
        var mc = Minecraft.getInstance();
        if (!active(mc) || tracked.isEmpty()) return;
        var camera = event.getCamera();
        float partial = camera.getPartialTickTime();
        double best = Double.POSITIVE_INFINITY;
        double nearest = Double.POSITIVE_INFINITY;
        double aspect = (double)mc.getWindow().getWidth() / mc.getWindow().getHeight();
        for (Entity entity : tracked) {
            if (!eligible(entity)) continue;
            if (entity instanceof ThrownTool knife) {
                marks.add(knife);
            } else if (entity instanceof LivingEntity living) {
                double padding = living.hasCustomName() || living instanceof Player ? .62 : .12;
                Vector4f head = projectPoint(event, living.getPosition(partial).add(0, living.getBbHeight() + padding, 0));
                if (onScreen(head)) seals.add(new Seal(living, head.x / head.w, -head.y / head.w));
            }
            Vec3 point = FlyingRaijin.sightPoint(entity, partial);
            Vector4f clip = projectPoint(event, point);
            // A close, tall target may only have its head or legs in view.
            if (!onScreen(clip) && entity instanceof LivingEntity living) {
                Vec3 base = living.getPosition(partial);
                point = base.add(0, living.getBbHeight() * (clip.y < 0 ? .93 : .07), 0);
                clip = projectPoint(event, point);
            }
            if (!onScreen(clip)) continue;
            float x = clip.x / clip.w;
            float y = -clip.y / clip.w;
            double score = x * x * aspect * aspect + y * y;
            double distance = point.distanceToSqr(camera.getPosition());
            if (score > best || (score == best && distance >= nearest)) continue;
            if (!FlyingRaijin.inSight(mc.player, entity)) continue;
            if (camera.isDetached() && entity instanceof ThrownTool knife && !knife.embedded()
                    && !FlyingRaijin.clear(mc.player, camera.getPosition(), point)) continue;
            target = new Aim(entity, x, y);
            best = score;
            nearest = distance;
        }
    }

    @SubscribeEvent
    public static void registerHud(RegisterGuiLayersEvent event) {
        // The hotbar and its item counts have their own depth. Render at the
        // top of the GUI stack so a rear marker can touch the bottom pixel.
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(NinjaTools.ID, "raijin_hud"),
                (gui, delta) -> hud(gui));
    }

    private static void hud(GuiGraphics gui) {
        var mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.screen != null || !active(mc)) return;
        if (target != null) noTargetTicks = 0;
        if (noTargetTicks > 0) {
            var hint = Component.translatable("message.shinobi_tools.no_target");
            gui.drawCenteredString(mc.font, hint, gui.guiWidth()/2, 34, 0xfffff5c0);
        }
        if (!marks.isEmpty() || !seals.isEmpty() || target != null) RaijinHud.draw(gui, mc, marks, seals, target);
    }
}
