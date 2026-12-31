package dev.shinobi.amaterasu.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBakery;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;

// Keep the vanilla model and animated UVs. Resolve the atlas again after a pack reload.
public final class Soot extends VertexConsumerWrapper {
    private final TextureAtlasSprite first = ModelBakery.FIRE_0.sprite();
    private final TextureAtlasSprite second = ModelBakery.FIRE_1.sprite();
    private final TextureAtlasSprite darkFirst = FireSprites.FIRST.sprite();
    private final TextureAtlasSprite darkSecond = FireSprites.SECOND.sprite();

    public Soot(VertexConsumer parent) { super(parent); }

    @Override
    public VertexConsumer setUv(float u, float v) {
        boolean one = u >= first.getU0() && u <= first.getU1() && v >= first.getV0() && v <= first.getV1();
        var src = one ? first : second;
        var dest = one ? darkFirst : darkSecond;
        parent.setUv(dest.getU(src.getUOffset(u)), dest.getV(src.getVOffset(v)));
        return this;
    }
}
