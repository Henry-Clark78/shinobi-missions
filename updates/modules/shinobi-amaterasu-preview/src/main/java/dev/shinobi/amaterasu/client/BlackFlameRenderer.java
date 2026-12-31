package dev.shinobi.amaterasu.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.shinobi.amaterasu.BlackFlame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.PipeBlock;

final class BlackFlameRenderer extends EntityRenderer<BlackFlame> {
    BlackFlameRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public ResourceLocation getTextureLocation(BlackFlame flame) { return TextureAtlas.LOCATION_BLOCKS; }

    private static BlockState model(long faces) {
        BlockState state = Blocks.FIRE.defaultBlockState();
        if ((faces & (1 << Direction.DOWN.ordinal())) != 0) return state;
        for (Direction face : Direction.values()) {
            if ((faces & (1 << face.ordinal())) != 0) state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(face), true);
        }
        return state;
    }

    @Override
    public void render(BlackFlame flame, float yaw, float partial, PoseStack poses,
                       MultiBufferSource buffers, int light) {
        long[] cells = flame.surfaces();
        var blocks = Minecraft.getInstance().getBlockRenderer();
        MultiBufferSource dark = type -> new Soot(buffers.getBuffer(type));
        for (int i = 0; i < cells.length; i += 2) {
            BlockPos pos = BlockPos.of(cells[i]);
            poses.pushPose();
            poses.translate(pos.getX()-flame.getX(), pos.getY()-flame.getY(), pos.getZ()-flame.getZ());
            blocks.renderSingleBlock(model(cells[i+1]), poses, dark, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            poses.popPose();
        }
    }
}
