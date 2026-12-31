package dev.shinobi.tools;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class FlyingRaijin {
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1, .81f, .18f), .58f);
    private static final int[] SIDES = {0, 1, -1, 2, -2, 3, -3, 4};

    private FlyingRaijin() {}

    public static boolean clear(Player player, Vec3 start, Vec3 end) {
        return player.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    public static Vec3 sightPoint(Entity target, float partialTick) {
        return target instanceof ThrownTool knife ? knife.sightPoint(partialTick)
                : target.getPosition(partialTick).add(0, target.getBbHeight() * .58, 0);
    }

    // The client checks the actual camera projection too. Only outlined targets
    // can pass through walls. A near-vertical throw has no meaningful azimuth.
    public static boolean inSight(Player player, Entity target) {
        Vec3 aim = sightPoint(target, 1);
        Vec3 eye = player.getEyePosition();
        Vec3 offset = target.position().subtract(eye);
        boolean flying = target instanceof ThrownTool tool && !tool.embedded();
        boolean vertical = flying && offset.horizontalDistanceSqr() < .25 && Math.abs(offset.y) > .5;
        return (vertical || Vec3.directionFromRotation(0, player.getYRot()).dot(offset) > 0)
                && player.getLookAngle().dot(aim.subtract(eye)) > 0
                && (!flying || clear(player, eye, aim));
    }

    private static boolean eligible(ServerPlayer player, @Nullable Entity target) {
        if (target instanceof ThrownTool knife) {
            return knife.markedBy(player) && (!knife.embedded()
                    || !player.level().noBlockCollision(null, AABB.ofSize(knife.position(), .13, .13, .13)));
        }
        return target instanceof LivingEntity living && !living.isSpectator() && KunaiMarks.has(player, living);
    }

    static void warp(ServerPlayer player, int id) {
        if (!player.isAlive() || player.isSpectator() || player.isSleeping()) return;
        if (player.isPassenger()) {
            player.displayClientMessage(Component.translatable("message.shinobi_tools.dismount"), true);
            return;
        }
        ServerLevel level = player.serverLevel();
        Entity target = level.getEntity(id);
        if (!eligible(player, target)
                || !level.getChunkSource().chunkMap.getPlayers(target.chunkPosition(), false).contains(player)
                || !inSight(player, target)) {
            player.displayClientMessage(Component.translatable("message.shinobi_tools.no_target"), true);
            return;
        }
        Vec3 feet = target instanceof ThrownTool knife ? landing(player, knife) : beside(player, (LivingEntity)target);
        if (feet == null) {
            player.displayClientMessage(Component.translatable("message.shinobi_tools.unsafe"), true);
            return;
        }
        Vec3 start = player.position();
        player.teleportTo(feet.x, feet.y, feet.z);
        if (player.position().distanceToSqr(feet) > .0001) return;
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        if (target instanceof LivingEntity living) {
            KunaiMarks.consume(player, living);
        } else if (target instanceof ThrownTool knife && !knife.embedded()) {
            player.setOnGround(false);
            knife.catchOnWarp(player);
        }
        // A lodged knife still uses vanilla touch range, shake delay and inventory checks.
        flash(level, start);
        flash(level, feet);
        level.playSound(null, feet.x, feet.y, feet.z, NinjaTools.FLYING_RAIJIN_SOUND.get(),
                SoundSource.PLAYERS, 1.0f, 1.0f);
    }

    @Nullable
    static Vec3 landing(ServerPlayer player, ThrownTool knife) {
        Vec3 tip = knife.position();
        if (!knife.embedded()) return safeSpace(player, tip);
        Vec3 feet = floorBelow(player, tip);
        if (feet != null) return feet;
        // Approach a wall-mounted knife from its exposed face, even when the
        // thrower has since walked behind the wall.
        Vec3 outward = knife.entryDirection().scale(-1).multiply(1, 0, 1).normalize();
        if (outward.lengthSqr() < .01) outward = player.position().subtract(tip).multiply(1, 0, 1).normalize();
        Vec3 beside = tip.add(outward.scale(.45));
        return clear(player, tip, beside) ? floorBelow(player, beside) : null;
    }

    @Nullable
    private static Vec3 beside(ServerPlayer player, LivingEntity target) {
        // The near side keeps the target in front. Try the flanks if that side
        // is occupied. Do not land in a neighboring room behind another wall.
        Vec3 center = target.position();
        Vec3 direction = player.position().subtract(center).multiply(1, 0, 1).normalize();
        if (direction.lengthSqr() < .01) direction = Vec3.directionFromRotation(0, player.getYRot()).scale(-1);
        double radius = (target.getBbWidth() + player.getBbWidth()) * .5 + .65;
        Vec3 chest = center.add(0, Math.min(.85, target.getBbHeight() * .5), 0);
        for (int side : SIDES) {
            Vec3 spot = center.add(direction.yRot((float)(side * Math.PI / 4)).scale(radius));
            Vec3 feet = target.onGround() ? floorBelow(player, spot) : safeSpace(player, spot);
            if (feet != null && !target.getBoundingBox().intersects(player.getDimensions(Pose.STANDING).makeBoundingBox(feet))
                    && clear(player, chest, feet.add(0, .85, 0))) return feet;
        }
        return null;
    }

    @Nullable
    private static Vec3 floorBelow(ServerPlayer player, Vec3 point) {
        var hit = player.level().clip(new ClipContext(point.add(0, .12, 0), point.add(0, -1.55, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection() != Direction.UP) return null;
        return safeSpace(player, hit.getLocation());
    }

    @Nullable
    private static Vec3 safeSpace(ServerPlayer player, Vec3 feet) {
        ServerLevel level = player.serverLevel();
        AABB body = player.getDimensions(Pose.STANDING).makeBoundingBox(feet);
        if (feet.y < level.getMinBuildHeight() || !level.getWorldBorder().isWithinBounds(body)
                || !level.noCollision(player, body) || level.containsAnyLiquid(body)) return null;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(body.getMinPosition().add(0, -.01, 0)),
                BlockPos.containing(body.getMaxPosition()))) {
            var state = level.getBlockState(pos);
            if (player.getType().isBlockDangerous(state) || state.is(Blocks.POWDER_SNOW)
                    || state.is(Blocks.NETHER_PORTAL) || state.is(Blocks.END_PORTAL)) return null;
        }
        return feet;
    }

    private static void flash(ServerLevel level, Vec3 feet) {
        level.sendParticles(GOLD, feet.x, feet.y + .55, feet.z, 12, .27, .25, .27, .06);
    }
}
