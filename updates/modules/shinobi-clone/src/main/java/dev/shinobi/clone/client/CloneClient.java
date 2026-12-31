package dev.shinobi.clone.client;

import dev.shinobi.clone.Rules;
import dev.shinobi.clone.ShinobiClone;
import dev.shinobi.clone.Summons;
import dev.shinobi.motion.SummonContact;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import org.lwjgl.glfw.GLFW;
import shinobi.jutsu.ClientJutsu;
import shinobi.jutsu.JutsuClient;
import shinobi.jutsu.JutsuWheelScreen;

@EventBusSubscriber(modid = ShinobiClone.ID, value = Dist.CLIENT)
public final class CloneClient {
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(ShinobiClone.ID, "textures/gui/shadow_clone.png");
    private static final ResourceLocation WOLF = ResourceLocation.fromNamespaceAndPath(ShinobiClone.ID, "textures/gui/summoning.png");
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ShinobiClone.SHADOW.get(), ShadowRenderer::new);
        event.registerEntityRenderer(ShinobiClone.WOLF.get(), PactWolfRenderer::new);
        event.registerEntityRenderer(ShinobiClone.MARK.get(), SigilRenderer::new);
    }
    @SubscribeEvent public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ShinobiClone.PUFF.get(), sprites -> (t,world,x,y,z,vx,vy,vz) ->
                new Puff(world,sprites,x,y,z,vx,vy,vz,false));
        event.registerSpriteSet(ShinobiClone.MIST.get(), sprites -> (t,world,x,y,z,vx,vy,vz) ->
                new Puff(world,sprites,x,y,z,vx,vy,vz,true));
    }

    // KeyboardHandler queues a click for each OS repeat before posting this event.
    // Keep the initial press. Holding the cast key must not recast a summon.
    @SubscribeEvent public static void ignoreRepeat(InputEvent.Key event) {
        if (event.getAction() == GLFW.GLFW_REPEAT && Minecraft.getInstance().screen == null
                && (Rules.TECHNIQUE.equals(ClientJutsu.selectedId()) || SummonContact.ID.equals(ClientJutsu.selectedId()))
                && JutsuClient.CAST.matches(event.getKey(), event.getScanCode())) {
            JutsuClient.CAST.consumeClick();
        }
    }

    public static int active() {
        var player = Minecraft.getInstance().player;
        return player == null ? 0 : player.getData(ShinobiClone.COUNT);
    }

    public static int wolfSeconds() {
        var player = Minecraft.getInstance().player;
        if (player == null) return 0;
        Long until = player.getExistingDataOrNull(ShinobiClone.UNTIL);
        return until == null ? 0 : Math.clamp(Math.ceilDiv(until - player.level().getGameTime(),20),0,Summons.LIFE/20);
    }

    // At GUI scale 3 the lower sectors land directly on the skill icons.
    // The wheel supplies its own labels and cooldowns while held open.
    @SubscribeEvent public static void wheel(RenderGuiEvent.Pre event) {
        if (Minecraft.getInstance().screen instanceof JutsuWheelScreen) event.setCanceled(true);
    }

    @SubscribeEvent public static void hud(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;
        var gui = event.getGuiGraphics();
        int x = Math.max(0, gui.guiWidth()/2 - 97) + 226, y = gui.guiHeight()-57;
        boolean wrap = x + 56 > gui.guiWidth();
        icon(mc,gui,Rules.TECHNIQUE,ICON,x,y,Rules.COOLDOWN,active());
        icon(mc,gui,SummonContact.ID,WOLF,wrap ? x : x+29,wrap ? y-28 : y,Summons.COOLDOWN,wolfSeconds());
    }

    private static void icon(Minecraft mc, net.minecraft.client.gui.GuiGraphics gui, String id,
                             ResourceLocation texture, int x, int y, int cooldown, int number) {
        boolean selected = id.equals(ClientJutsu.selectedId());
        int slot = selected ? ClientJutsu.selected() : -1;
        for (int i=0; i<Rules.SLOTS && slot < 0; i++) if (id.equals(ClientJutsu.slot(i))) slot = i;
        if (slot < 0) return;
        int remaining = ClientJutsu.cooldown(slot);
        gui.fill(x,y,x+22,y+22,selected ? 0xFF8A38DD : 0xFF3E3942);
        gui.fill(x+2,y+2,x+20,y+20,0xFF08070B);
        gui.blit(texture,x+2,y+2,18,18,0f,0f,32,32,32,32);
        if (remaining > 0) {
            int h = Mth.clamp(Mth.ceil(18f * remaining / cooldown), 1, 18);
            gui.fill(x+2,y+20-h,x+20,y+20,0xA2080410);
            gui.drawCenteredString(mc.font,Integer.toString((remaining+19)/20),x+11,y+7,0xFFF2F8FF);
        }
        if (number > 0) {
            String count = Integer.toString(number);
            int width = mc.font.width(count);
            gui.fill(x+19-width/2-1,y-3,x+19+(width+1)/2+1,y+7,0xFF123245);
            gui.drawCenteredString(mc.font,count,x+19,y-2,0xFFA5F3FF);
        }
    }
}
