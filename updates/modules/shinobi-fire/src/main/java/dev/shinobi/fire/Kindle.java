package dev.shinobi.fire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

final class Kindle {
    private Kindle() {}

    static void at(ServerPlayer caster, BlockHitResult hit) {
        ServerLevel level = caster.serverLevel();
        BlockPos block = hit.getBlockPos();
        Direction face = hit.getDirection();
        if (!level.mayInteract(caster, block) || !caster.mayBuild()) return;
        BlockState state = level.getBlockState(block);
        if (CampfireBlock.canLight(state) || CandleBlock.canLight(state) || CandleCakeBlock.canLight(state)) {
            place(caster, block, face, state.setValue(BlockStateProperties.LIT, true));
            return;
        }
        BlockPos front = block.relative(face);
        if (fire(caster, front, face)) return;
        // A stone wall doesn't itself support wall fire. Prefer an exposed top
        // or the air at its foot, never the hidden side of a wall.
        if (face.getAxis().isHorizontal() && level.isEmptyBlock(front)) {
            if (!fire(caster, block.above(), Direction.UP)) fire(caster, front.below(), Direction.UP);
        }
    }

    // True means a valid site was found. A denied placement must not try a second site.
    private static boolean fire(ServerPlayer caster, BlockPos pos, Direction face) {
        ServerLevel level = caster.serverLevel();
        if (!level.isInWorldBounds(pos) || !level.hasChunkAt(pos) || !level.isEmptyBlock(pos)) return false;
        BlockState flame = BaseFireBlock.getState(level, pos);
        if (!flame.canSurvive(level, pos)) return false;
        place(caster, pos, face, flame);
        return true;
    }

    private static void place(ServerPlayer caster, BlockPos pos, Direction face, BlockState next) {
        ServerLevel level = caster.serverLevel();
        if (!level.mayInteract(caster, pos) || !caster.mayUseItemAt(pos, face, ItemStack.EMPTY)) return;
        var before = BlockSnapshot.create(level.dimension(), level, pos);
        if (!level.setBlockAndUpdate(pos, next)) return;
        if (EventHooks.onBlockPlace(caster, before, face)) {
            before.restore();
            return;
        }
        level.gameEvent(caster, next.getBlock() instanceof BaseFireBlock ? GameEvent.BLOCK_PLACE : GameEvent.BLOCK_CHANGE, pos);
    }
}
