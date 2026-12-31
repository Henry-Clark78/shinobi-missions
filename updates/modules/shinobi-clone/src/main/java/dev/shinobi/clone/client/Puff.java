package dev.shinobi.clone.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;

final class Puff extends TextureSheetParticle {
    private final SpriteSet sprites;
    private final boolean compact;

    Puff(ClientLevel world, SpriteSet sprites, double x, double y, double z, double vx, double vy, double vz, boolean compact) {
        super(world,x,y,z);
        this.sprites = sprites;
        this.compact = compact;
        xd = vx;
        yd = vy;
        zd = vz;
        friction = .86f;
        gravity = -.046f;
        lifetime = compact ? 8 + random.nextInt(3) : 10 + random.nextInt(5);
        quadSize = compact ? .36f + random.nextFloat()*.12f : .44f + random.nextFloat()*.24f;
        hasPhysics = false;
        setSpriteFromAge(sprites);
    }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_OPAQUE; }
    @Override public float getQuadSize(float partial) {
        if (compact) return quadSize * (1.02f - .34f*Mth.clamp((age+partial-2)/6f,0,1));
        return quadSize * (.63f + .48f*Mth.clamp((age+partial)/3f, 0, 1));
    }
    @Override public void tick() {
        super.tick();
        setSpriteFromAge(sprites);
    }
}
