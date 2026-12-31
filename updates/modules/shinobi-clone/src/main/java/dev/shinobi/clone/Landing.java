package dev.shinobi.clone;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class Landing {
    static final double ROW_SPACING = 1.48;
    private Landing() {}

    static Vec3 right(float yaw) {
        double a = Math.toRadians(yaw);
        return new Vec3(-Math.cos(a), 0, -Math.sin(a));
    }

    static Vec3 forward(float yaw) {
        Vec3 right = right(yaw);
        return new Vec3(right.z, 0, -right.x);
    }

    static int side(int slot) { return (slot & 1) == 0 ? -1 : 1; }

    // Stagger adjacent ranks so the rear copies can see past the front pair.
    static double width(int row) { return (row & 1) == 0 ? 1.55 : .94; }

    static Vec3 find(ServerPlayer caster, int slot) {
        float yaw = caster.getYRot();
        Vec3 right = right(yaw), forward = forward(yaw);
        // Try the new member's place, then nearby shoulders or a corridor.
        int row = slot / 2;
        int preferred = side(slot);
        for (int rank = row; rank >= 0; rank--) {
            for (int sign : new int[]{preferred,-preferred}) {
                Vec3 wish = caster.position().add(right.scale(width(rank)*sign))
                        .add(forward.scale(.12 - ROW_SPACING*rank));
                Vec3 feet = ground(caster, wish);
                if (feet != null) return feet;
            }
        }
        for (double[] pair : new double[][]{{1.03,-.18},{1.28,-1.12},{.85,1.25},{0,1.45},{0,-1.45}}) {
            for (int sign : new int[]{preferred,-preferred}) {
                Vec3 wish = caster.position().add(right.scale(pair[0]*sign)).add(forward.scale(pair[1]));
                Vec3 feet = ground(caster, wish);
                if (feet != null) return feet;
                if (pair[0] == 0) break;
            }
        }
        return null;
    }

    static Vec3 ground(ServerPlayer caster, Vec3 wish) {
        return ground(caster, wish, null, 1.8);
    }

    static Vec3 ground(ServerPlayer caster, Vec3 wish, Entity ignore, double height) {
        var level = caster.serverLevel();
        BlockPos block = BlockPos.containing(wish);
        if (!level.isLoaded(block) || !level.getWorldBorder().isWithinBounds(block)) return null;
        var floor = level.clip(new ClipContext(wish.add(0,1.05,0), wish.add(0,-1.25,0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (floor.getType() == HitResult.Type.MISS || floor.isInside()) return null;
        Vec3 feet = floor.getLocation();
        var body = AABB.ofSize(feet.add(0,height*.5+.01,0), .62, height, .62);
        if (!level.noCollision(caster, body) || !level.getWorldBorder().isWithinBounds(body)
                || level.containsAnyLiquid(body) || !level.getEntities(caster, body, e -> e != ignore && e.isAlive() && e.isPickable()).isEmpty()) return null;
        for (var p : BlockPos.betweenClosed(BlockPos.containing(body.minX, feet.y-.05, body.minZ),
                BlockPos.containing(body.maxX, body.maxY, body.maxZ))) {
            var s = level.getBlockState(p);
            if (s.is(BlockTags.FIRE) || s.is(Blocks.CACTUS) || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.CAMPFIRE)
                    || s.is(Blocks.SOUL_CAMPFIRE) || s.is(Blocks.POWDER_SNOW) || s.is(Blocks.SWEET_BERRY_BUSH)
                    || s.is(Blocks.WITHER_ROSE) || s.is(Blocks.NETHER_PORTAL)) return null;
        }
        var path = level.clip(new ClipContext(caster.getEyePosition(), feet.add(0,Math.min(1.25,height*.8),0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return path.getType() == HitResult.Type.MISS ? feet : null;
    }
}
