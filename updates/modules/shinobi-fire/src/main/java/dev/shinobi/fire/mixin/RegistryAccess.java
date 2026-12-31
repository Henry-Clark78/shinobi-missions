package dev.shinobi.fire.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import shinobi.jutsu.Jutsu;
import shinobi.jutsu.JutsuRegistry;

@Mixin(value = JutsuRegistry.class, remap = false)
public interface RegistryAccess {
    @Invoker("add")
    static void fire$register(Jutsu jutsu) {
        throw new AssertionError("Missing shinobi_fire registration invoker");
    }
}
