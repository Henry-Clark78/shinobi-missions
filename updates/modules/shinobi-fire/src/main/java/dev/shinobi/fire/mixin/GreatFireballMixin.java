package dev.shinobi.fire.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.shinobi.fire.FlightSegment;
import dev.shinobi.fire.GreatFireball;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Fireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import shinobi.jutsu.FireballEntity;

@Mixin(value = FireballEntity.class, remap = false)
abstract class GreatFireballMixin extends Fireball implements FlightSegment.Holder {
    @Unique private FlightSegment shinobiFire$segment;

    @Override
    public FlightSegment shinobiFire$flight() { return shinobiFire$segment; }

    @Inject(method = "tick", at = @At("HEAD"))
    private void fire$nextFrame(CallbackInfo ci) {
        if (level().isClientSide) {
            shinobiFire$segment = FlightSegment.advance(shinobiFire$segment, position(), getDeltaMovement());
        }
    }

    protected GreatFireballMixin(EntityType<? extends Fireball> type, Level level) {
        super(type, level);
    }

    @Inject(method = {
        "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;)V",
        "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/Level;)V"
    }, at = @At("RETURN"), require = 2)
    private void fire$atLaunch(CallbackInfo ci) { refreshDimensions(); }

    // Vanilla's overlay stacks flames above the entity origin according to its
    // bounding width. A grown fireball already has an emissive renderer.
    @Override
    public boolean displayFireAnimation() { return false; }

    @Override
    protected ParticleOptions getTrailParticle() { return null; }

    @Inject(method = "emitEffects", at = @At("HEAD"), cancellable = true)
    private void fire$wake(float ignored, CallbackInfo ci) {
        ci.cancel();
        double diameter = GreatFireball.diameter(tickCount);
        var center = shinobiFire$segment.to().add(0, GreatFireball.lift(diameter), 0);
        var back = getDeltaMovement().normalize().reverse();
        for (int i = 0; i < 4; i++) {
            var offset = new Vec3(
                    random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            boolean smoke = i == 0 && tickCount > 3;
            var spark = center.add(offset.scale(diameter * .43))
                    .add(back.scale(diameter * (smoke ? .54 : .20)));
            level().addParticle(smoke ? ParticleTypes.SMOKE : ParticleTypes.SMALL_FLAME,
                    spark.x, spark.y, spark.z, offset.x * .035, .015 + offset.y * .035, offset.z * .035);
        }
    }

    @ModifyReturnValue(method = "getDimensions", at = @At("RETURN"))
    private EntityDimensions fire$grow(EntityDimensions original) {
        float diameter = GreatFireball.diameter(tickCount);
        return EntityDimensions.scalable(diameter, diameter);
    }

    @Override
    protected AABB makeBoundingBox() {
        double d = getBbWidth();
        return AABB.ofSize(position().add(0, GreatFireball.lift(d), 0), d, d, d);
    }

    // The projectile must never be moved around obstructions by the generic
    // creature resize logic. The swept collision below handles growth directly.
    @Override
    public boolean fudgePositionAfterSizeChange(EntityDimensions old) { return false; }

    @ModifyReturnValue(method = "visualScale", at = @At("RETURN"))
    private float fire$visual(float original, float partial) {
        return GreatFireball.diameter(tickCount - 1 + partial) / 2.6f;
    }

    // The original extra test measured distance to feet, ignored solid walls and
    // could trigger a second detonation after the direct hit had already discarded the ball.
    @Inject(method = "proximityTarget", at = @At("HEAD"), cancellable = true)
    private void fire$singleImpact(CallbackInfoReturnable<LivingEntity> cir) {
        cir.setReturnValue(null);
    }
}
