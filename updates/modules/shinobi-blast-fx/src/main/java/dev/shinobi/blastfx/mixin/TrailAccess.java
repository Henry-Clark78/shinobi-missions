package dev.shinobi.blastfx.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Read the original server-synchronised distance and its cached visibility rays. */
@Mixin(targets = "shinobi.jutsu.FlameTrail", remap = false)
public interface TrailAccess {
    @Invoker("length") float blastfx$length();
    @Invoker("idle") float blastfx$idle(float partialTick);
    @Invoker("visible") boolean blastfx$visible(float[] sample);
}
