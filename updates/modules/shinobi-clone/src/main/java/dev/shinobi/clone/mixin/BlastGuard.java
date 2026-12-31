package dev.shinobi.clone.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.shinobi.clone.Shadow;
import dev.shinobi.clone.PactWolf;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import shinobi.jutsu.FireballEntity;

@Mixin(value = FireballEntity.class, remap = false)
abstract class BlastGuard {
    // The original blast ignites and pushes even after hurt() returns false.
    @WrapOperation(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isAlive()Z"))
    private boolean shadow$friendly(LivingEntity victim, Operation<Boolean> original) {
        var owner = ((FireballEntity)(Object)this).getOwner();
        if (owner != null && (victim instanceof Shadow copy && copy.caster() == owner
                || victim instanceof PactWolf wolf && wolf.getOwner() == owner)) return false;
        return original.call(victim);
    }
}
