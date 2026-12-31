package dev.shinobi.motion;

import dev.shinobi.abilities.Windup;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import shinobi.jutsu.ClientJutsu;

/** One animation clock per player, independent of how often the skin or armor is drawn. */
@Mod(value = HandSeals.ID, dist = Dist.CLIENT)
public final class ShinobiMotion {
    private static final Map<AbstractClientPlayer, Cast> CASTS = new WeakHashMap<>();

    private static final class Cast {
        final SealAnimation animation = new SealAnimation();
        String id;
        int start;

        void sample(AbstractClientPlayer player, String next, float partial, boolean self) {
            int ticks = player.tickCount;
            if (!java.util.Objects.equals(id,next)) {
                if (next != null) {
                    start = ticks;
                    animation.begin(next,Windup.ticksFor(next),partial);
                } else {
                    boolean release = self && id.equals(ClientJutsu.selectedId()) && ClientJutsu.cooling();
                    animation.finish(player,ticks-start+partial,release);
                }
                id = next;
            }
            animation.sample(ticks-start+partial);
        }
    }

    public ShinobiMotion() {
        NeoForge.EVENT_BUS.addListener(this::frame);
        NeoForge.EVENT_BUS.addListener(SprintPose::tick);
    }

    public static void setRunningEnabled(boolean enabled) {
        SprintPose.enabled = enabled;
    }

    public static float kneeling(AbstractClientPlayer player) {
        Cast cast = CASTS.get(player);
        return cast == null || player.isPassenger() ? 0 : cast.animation.kneel();
    }

    public static boolean pose(AbstractClientPlayer player, PlayerModel<?> model,
                               float walk, float amount, float age) {
        if (age == 0 && amount == 0 && walk == 0) return false;
        Cast cast = CASTS.get(player);
        boolean running = SprintPose.apply(player,model,walk,amount,cast == null ? 0 : cast.animation.sprintSuppression());
        boolean posed = cast != null && cast.animation.apply(player,model);
        return running || posed;
    }

    private void frame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) { CASTS.clear(); return; }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (var player : mc.level.players()) {
            if (!player.isAlive() || player.isSpectator()) {
                CASTS.remove(player);
                continue;
            }
            boolean self = player == mc.player;
            Windup wind = self ? player.getExistingDataOrNull(Windup.ACTIVE) : null;
            String id = self ? (wind == null ? null : wind.id()) : player.getExistingDataOrNull(HandSeals.SIGN);
            if ("amaterasu".equals(id) || "".equals(id)) id = null;
            Cast cast = CASTS.get(player);
            if (cast == null) {
                if (id == null) continue;
                CASTS.put(player,cast = new Cast());
            }
            cast.sample(player,id,partial,self);
            if (id == null && !cast.animation.active()) CASTS.remove(player);
        }
    }
}
