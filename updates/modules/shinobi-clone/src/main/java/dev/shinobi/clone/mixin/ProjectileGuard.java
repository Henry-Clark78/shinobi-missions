package dev.shinobi.clone.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.shinobi.clone.Shadow;
import dev.shinobi.clone.PactWolf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Projectile.class)
abstract class ProjectileGuard {
    @ModifyReturnValue(method = "canHitEntity", at = @At("RETURN"))
    private boolean shadow$passThrough(boolean hit, Entity target) {
        if (hit && (Object)this instanceof net.minecraft.world.entity.projectile.AbstractArrow tool && !target.level().isClientSide
                && tool.getOwner() instanceof Shadow copy)
            return copy.hostile(target);
        if (hit && (target instanceof Shadow || target instanceof PactWolf)) {
            var shooter = ((Projectile)(Object)this).getOwner();
            if (shooter != null && target.isAlliedTo(shooter)) return false;
        }
        return hit;
    }
}
