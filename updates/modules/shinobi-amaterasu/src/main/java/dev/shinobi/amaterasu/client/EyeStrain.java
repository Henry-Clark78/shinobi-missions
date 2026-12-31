package dev.shinobi.amaterasu.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.shinobi.amaterasu.AmaterasuMod;
import dev.shinobi.amaterasu.EyeConfig;
import dev.shinobi.amaterasu.EyeConfig.Style;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import java.io.IOException;
import java.lang.ref.WeakReference;

@EventBusSubscriber(modid = AmaterasuMod.ID, value = Dist.CLIENT)
public final class EyeStrain {
    private static Style style = Style.PRESSURE;
    private static ShaderInstance shader;
    private static WeakReference<LocalPlayer> caster = new WeakReference<>(null);
    private static int start;

    @SubscribeEvent
    public static void shaders(RegisterShadersEvent event) throws IOException {
        var id = ResourceLocation.fromNamespaceAndPath(AmaterasuMod.ID, "eye_strain");
        event.registerShader(new ShaderInstance(event.getResourceProvider(), id,
                DefaultVertexFormat.POSITION_TEX), loaded -> shader = loaded);
    }

    public static void begin() {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        caster = new WeakReference<>(player);
        style = EyeConfig.STYLE.get();
        start = player.tickCount;
    }

    public static void interrupt() {
        caster.clear();
    }

    static float elapsed(double partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || caster.get() != mc.player) return -1;
        int ticks = mc.player.tickCount - start;
        if (ticks < 0 || ticks >= AmaterasuMod.WINDUP_TICKS + 7 || !mc.player.isAlive() || mc.player.isSpectator()) {
            interrupt();
            return -1;
        }
        if (mc.screen != null || mc.getCameraEntity() != mc.player
                || !mc.options.getCameraType().isFirstPerson()) return -1;
        return ticks + (float)partial;
    }

    // The animation has ten beats before the hit, then a brief real-time fade.
    private static float animationTime(double partial) {
        float ticks = elapsed(partial);
        if (ticks >= AmaterasuMod.WINDUP_TICKS) return 10 + ticks - AmaterasuMod.WINDUP_TICKS;
        return ticks * 10 / AmaterasuMod.WINDUP_TICKS;
    }

    private static float ease(float lo, float hi, float tick) {
        float t = Mth.clamp((tick - lo) / (hi - lo), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float impulse(float t, float at, float width) {
        float x = (t - at) / width;
        return (float) Math.exp(-x*x);
    }

    // Only the render camera moves. The server ray still uses the player's look vector.
    @SubscribeEvent
    public static void tremor(ViewportEvent.ComputeCameraAngles event) {
        float t = animationTime(event.getPartialTick());
        if (t < 0 || t >= 14) return;
        float gain = Minecraft.getInstance().options.damageTiltStrength().get().floatValue();
        float pitch, yaw, roll;
        if (style == Style.TEAR) {
            float ache = ease(0, 5.8f, t) * (1 - ease(6, 9.4f, t));
            float flinch = impulse(t, 6.5f, 0.75f) - 0.72f * impulse(t, 7.7f, 0.62f)
                    + 0.28f * impulse(t, 8.7f, 0.55f);
            pitch = 0.26f * ache + 0.44f * flinch;
            yaw = -0.28f * flinch;
            roll = 0.37f * ache + 0.18f * flinch;
        } else {
            float pressure = impulse(t, 3.0f, 1.2f) + impulse(t, 7.7f, 1.25f);
            float recoil = impulse(t, 8.1f, 0.5f) - 0.64f * impulse(t, 9.0f, 0.47f)
                    + 0.25f * impulse(t, 9.8f, 0.5f);
            pitch = -0.16f * pressure + 0.45f * recoil;
            yaw = 0.12f * pressure + 0.26f * recoil;
            roll = -0.46f * pressure + 0.27f * recoil;
        }
        event.setPitch(event.getPitch() + gain * pitch);
        event.setYaw(event.getYaw() + gain * yaw);
        event.setRoll(event.getRoll() + gain * roll);
    }

    @SubscribeEvent
    public static void focus(ViewportEvent.ComputeFov event) {
        if (!event.usedConfiguredFov()) return;
        float t = animationTime(event.getPartialTick());
        if (t < 0 || t >= 14) return;
        double scale = Minecraft.getInstance().options.fovEffectScale().get();
        double pull = style == Style.TEAR
                ? 0.033 * ease(0, 8, t) * (1 - ease(8.5f, 12.8f, t))
                : 0.108 * ease(0, 8, t) * (1 - ease(8.35f, 11.45f, t))
                        - 0.009 * impulse(t, 11.5f, 0.86f);
        event.setFOV(event.getFOV() * (1 - scale * pull));
    }

    @SubscribeEvent
    public static void blood(RenderGuiEvent.Pre event) {
        float tick = animationTime(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (tick < 0 || shader == null) return;
        var mc = Minecraft.getInstance();
        float strength = mc.options.screenEffectScale().get().floatValue();
        if (strength == 0) return;
        var gui = event.getGuiGraphics();
        gui.flush();
        var previous = RenderSystem.getShader();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        try {
            float w = gui.guiWidth(), h = gui.guiHeight();
            RenderSystem.setShader(() -> shader);
            shader.safeGetUniform("Effect").set(tick, w/h, style == Style.TEAR ? 0f : 1f, strength);
            var pose = gui.pose().last().pose();
            var b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
            b.addVertex(pose, 0, 0, 0).setUv(0, 0);
            b.addVertex(pose, 0, h, 0).setUv(0, 1);
            b.addVertex(pose, w, h, 0).setUv(1, 1);
            b.addVertex(pose, w, 0, 0).setUv(1, 0);
            BufferUploader.drawWithShader(b.buildOrThrow());
        } finally {
            RenderSystem.setShader(() -> previous);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
        }
    }
}
