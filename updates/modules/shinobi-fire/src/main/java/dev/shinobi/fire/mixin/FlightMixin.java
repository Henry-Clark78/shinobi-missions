package dev.shinobi.fire.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.shinobi.fire.GreatFireball;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import shinobi.jutsu.FireballEntity;

@Mixin(value = AbstractHurtingProjectile.class, remap = false)
abstract class FlightMixin {
    // Intercept only the collision query. The standard NeoForge impact event,
    // deflection, original damage, explosion and movement all remain in place.
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getHitResultOnMoveVector(Lnet/minecraft/world/entity/Entity;Ljava/util/function/Predicate;Lnet/minecraft/world/level/ClipContext$Block;)Lnet/minecraft/world/phys/HitResult;"))
    private HitResult fire$trace(Entity projectile, Predicate<Entity> filter, ClipContext.Block mode,
                                 Operation<HitResult> original) {
        if (!(projectile instanceof FireballEntity ball)) return original.call(projectile, filter, mode);
        HitResult hit = GreatFireball.trace(ball, filter);
        if (hit != null) return hit;
        var end = ball.position().add(ball.getDeltaMovement());
        return BlockHitResult.miss(end, Direction.UP, BlockPos.containing(end));
    }
}
