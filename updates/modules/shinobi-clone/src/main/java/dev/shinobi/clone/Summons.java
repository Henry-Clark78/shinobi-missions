package dev.shinobi.clone;

import dev.shinobi.abilities.Windup;
import dev.shinobi.motion.HandSeals;
import dev.shinobi.motion.SummonContact;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import shinobi.core.Shinobi;
import shinobi.jutsu.JutsuPlayerData;
import shinobi.jutsu.JutsuService;

/** One server-side contract per player, never serialized into a world or copied on respawn. */
public final class Summons {
    public static final int LIFE = 20 * 60, COOLDOWN = 20 * 2;
    private SummoningMark mark;
    private PactWolf wolf;
    private long until;

    private static boolean grounded(ServerPlayer player) {
        return player.onGround() && !player.isPassenger() && !player.isInWater() && !player.isInLava()
                && !player.isSwimming() && !player.isFallFlying() && !player.isSleeping();
    }

    public static boolean handleRequest(ServerPlayer player) {
        if (player.isShiftKeyDown()) {
            var pact = player.getExistingDataOrNull(ShinobiClone.CONTRACT);
            if (pact != null && pact.wolf != null) pact.wolf.depart();
            else JutsuService.message(player, "没有可送回的通灵兽", ChatFormatting.GRAY);
            return true;
        }
        if (player.isSpectator()) return true;
        if (!grounded(player) && JutsuPlayerData.cooldown(player, SummonContact.ID) == 0) {
            JutsuService.message(player, "请站稳后再通灵", ChatFormatting.GOLD);
            return true;
        }
        return false;
    }

    // Use exactly the same model-space offsets as the planted arm. Require a
    // supporting face here, independently of the larger space needed by the wolf.
    private static Vec3 palm(ServerPlayer p) {
        if (!grounded(p)) return null;
        int side = p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        Vec3 point = p.position().add(Landing.forward(p.getYRot()).scale(SummonContact.FORWARD))
                .add(Landing.right(p.getYRot()).scale(side * SummonContact.ACROSS));
        var level = p.serverLevel();
        var pos = BlockPos.containing(point);
        if (!level.isLoaded(pos) || !level.getWorldBorder().isWithinBounds(pos)) return null;
        var surface = level.clip(new ClipContext(point.add(0,.20,0), point.add(0,-.20,0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (surface.getType() == HitResult.Type.MISS || surface.isInside()
                || !level.getFluidState(BlockPos.containing(surface.getLocation().add(0,.01,0))).isEmpty()) return null;
        return surface.getLocation();
    }

    static void contact(ServerPlayer p) {
        Summons pact = p.getData(ShinobiClone.CONTRACT);
        Vec3 at = palm(p);
        if (at == null) {
            pact.clearInk();
            return;
        }
        if (pact.mark != null && !pact.mark.isRemoved()) {
            pact.mark.setPos(at);
            return;
        }
        var level = p.serverLevel();
        var ink = new SummoningMark(ShinobiClone.MARK.get(), level);
        ink.setPos(at);
        if (!level.addFreshEntity(ink)) return;
        pact.mark = ink;
        level.playSound(null, at.x,at.y,at.z, SoundEvents.WOOL_HIT, SoundSource.PLAYERS, .82f,.80f);
        level.playSound(null, at.x,at.y,at.z, SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, .45f,.75f);
    }

    static boolean release(ServerPlayer p) {
        var pact = p.getData(ShinobiClone.CONTRACT);
        if (p.isSpectator() || !p.isAlive() || Shinobi.isMeditating(p) || HandSeals.blocked(p, SummonContact.ID)
                || !JutsuPlayerData.isLearned(p, SummonContact.ID)
                || JutsuPlayerData.cooldown(p, SummonContact.ID) > 0) {
            pact.clearInk();
            return false;
        }
        Vec3 at = palm(p);
        // The wolf stands slightly beyond the contact point so its body clears the bent arm.
        Vec3 feet = at == null ? null : Landing.ground(p,
                at.add(Landing.forward(p.getYRot()).scale(.62)), pact.wolf, .85);
        if (feet == null || Math.abs(feet.y-at.y) > .20) {
            pact.clearInk();
            JutsuService.message(p, "前方没有适合通灵的平地", ChatFormatting.GOLD);
            return false;
        }
        var level = p.serverLevel();
        PactWolf wolf = pact.wolf;
        boolean fresh = wolf == null || wolf.isRemoved();
        if (fresh) {
            wolf = new PactWolf(ShinobiClone.WOLF.get(), level);
            wolf.bind(p);
        } else if (wolf.distanceToSqr(feet) > 4) {
            Smoke.wolf(wolf, false);
        }
        wolf.arrive(feet, p.getYRot() + (p.getMainArm()==HumanoidArm.RIGHT ? 38 : -38));
        if (fresh && (!level.addFreshEntity(wolf) || !wolf.isAlive())) {
            pact.clearInk();
            return false;
        }
        pact.wolf = wolf;
        pact.until = level.getGameTime() + LIFE;
        p.setData(ShinobiClone.UNTIL, pact.until);
        if (pact.mark != null) pact.mark.release();
        pact.mark = null;
        Smoke.wolf(wolf, true);
        return true;
    }

    private void clearInk() {
        if (mark == null) return;
        mark.discard();
        mark = null;
    }

    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        var pact = p.getExistingDataOrNull(ShinobiClone.CONTRACT);
        if (pact == null) return;
        if (!p.isAlive() || p.isSpectator() || p.isRemoved()) {
            close(p);
            return;
        }
        if (pact.mark != null) {
            var windup = p.getExistingDataOrNull(Windup.ACTIVE);
            if (windup == null || !SummonContact.ID.equals(windup.id())) pact.clearInk();
        }
        // Use the owner's clock, even if the wolf walks out of entity ticking range.
        if (pact.wolf != null && p.level().getGameTime() >= pact.until) pact.wolf.depart();
        if (pact.mark == null && pact.wolf == null) p.removeData(ShinobiClone.CONTRACT);
    }

    static void departed(ServerPlayer p, PactWolf wolf) {
        var pact = p.getExistingDataOrNull(ShinobiClone.CONTRACT);
        if (pact == null || pact.wolf != wolf) return;
        pact.wolf = null;
        p.removeData(ShinobiClone.UNTIL);
    }

    static void close(ServerPlayer p) {
        var pact = p.getExistingDataOrNull(ShinobiClone.CONTRACT);
        if (pact == null) return;
        pact.clearInk();
        if (pact.wolf != null) pact.wolf.depart();
        p.removeData(ShinobiClone.CONTRACT);
    }
}
