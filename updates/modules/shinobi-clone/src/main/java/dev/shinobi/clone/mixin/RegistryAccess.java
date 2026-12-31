package dev.shinobi.clone.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import shinobi.jutsu.Jutsu;
import shinobi.jutsu.JutsuRegistry;

@Mixin(value = JutsuRegistry.class, remap = false)
public interface RegistryAccess {
    @Invoker("add")
    static void shadow$register(Jutsu skill) { throw new AssertionError("Missing registry invoker"); }
}
