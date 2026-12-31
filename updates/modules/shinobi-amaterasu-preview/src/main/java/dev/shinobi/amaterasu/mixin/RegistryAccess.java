package dev.shinobi.amaterasu.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import shinobi.jutsu.Jutsu;
import shinobi.jutsu.JutsuRegistry;

@Mixin(value = JutsuRegistry.class, remap = false)
public interface RegistryAccess {
    @Invoker("add")
    static void register(Jutsu technique) {
        throw new AssertionError("Jutsu registry access was not applied");
    }
}
