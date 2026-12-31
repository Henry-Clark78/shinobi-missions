package dev.shinobi.clone.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.shinobi.clone.PactWolf;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.world.entity.animal.Wolf;

/** Let the first compact puff form before showing the vanilla wolf and collar. */
final class PactWolfRenderer extends WolfRenderer {
    PactWolfRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public void render(Wolf wolf, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource source, int light) {
        if (wolf instanceof PactWolf companion && companion.emerging()) return;
        super.render(wolf,yaw,partial,pose,source,light);
    }
}
