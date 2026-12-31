package dev.shinobi.amaterasu.client;

import com.mojang.serialization.MapCodec;
import dev.shinobi.amaterasu.AmaterasuMod;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor.ABGR32;
import net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent;

// Load the current pack a second time under our namespace. Frame timing, dimensions,
// alpha and mip generation are left to the game's normal atlas loader.
public final class FireSprites implements SpriteSource {
    private static final SpriteSourceType TYPE = new SpriteSourceType(MapCodec.unit(new FireSprites()));
    public static final Material FIRST = material("block/fire_0");
    public static final Material SECOND = material("block/fire_1");

    private static Material material(String name) {
        return new Material(TextureAtlas.LOCATION_BLOCKS, ResourceLocation.fromNamespaceAndPath(AmaterasuMod.ID, name));
    }

    static void register(RegisterSpriteSourceTypesEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath(AmaterasuMod.ID, "fire"), TYPE);
    }

    @Override public SpriteSourceType type() { return TYPE; }

    @Override public void run(ResourceManager resources, Output out) {
        load(resources, out, ModelBakery.FIRE_0, FIRST);
        load(resources, out, ModelBakery.FIRE_1, SECOND);
    }

    private void load(ResourceManager resources, Output out, Material source, Material dest) {
        resources.getResource(TEXTURE_ID_CONVERTER.idToFile(source.texture())).ifPresent(resource ->
            out.add(dest.texture(), loader -> loader.loadSprite(dest.texture(), resource, (id, size, pixels, metadata) -> {
                for (int y = 0; y < pixels.getHeight(); y++) {
                    for (int x = 0; x < pixels.getWidth(); x++) {
                        int rgba = pixels.getPixelRGBA(x, y);
                        int luma = (ABGR32.red(rgba) * 3 + ABGR32.green(rgba) * 6 + ABGR32.blue(rgba)) / 10;
                        int tone = 3 + luma * luma * luma / 245000;
                        pixels.setPixelRGBA(x, y, ABGR32.color(ABGR32.alpha(rgba), tone + 3 + tone / 5, tone, tone + 1));
                    }
                }
                return new SpriteContents(id, size, pixels, metadata);
            })));
    }
}
