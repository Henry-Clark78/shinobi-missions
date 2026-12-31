package dev.shinobi.fire;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import net.neoforged.neoforge.event.EventHooks;
import shinobi.jutsu.JutsuDamage;

public final class PhoenixSpark extends Projectile implements IEntityWithComplexSpawn {
    public static final float SIZE = .64f;
    public static final float DAMAGE = 4f;
    public static final int BURN_SECONDS = 3;
    private Fan path;
    private int steps;

    public PhoenixSpark(EntityType<? extends PhoenixSpark> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    static boolean launch(ServerPlayer caster, int index) {
        ServerLevel level = caster.serverLevel();
        var spark = new PhoenixSpark(FireStyle.SPARK.get(), level);
        spark.setOwner(caster);
        spark.path = Fan.aim(caster.getEyePosition(), caster.getLookAngle(), caster.getYRot(), index);
        spark.setPos(spark.path.mouth());
        spark.setDeltaMovement(spark.path.at(Fan.SPEED).subtract(spark.position()));
        if (!level.addFreshEntity(spark)) return false;
        level.playSound(null, spark.getX(), spark.getY(), spark.getZ(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, index == 0 ? .56f : .31f, 1.34f + (index % 3) * .13f);
        return true;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected AABB makeBoundingBox() {
        return AABB.ofSize(position(), SIZE, SIZE, SIZE);
    }

    // The curve is immutable once a seed leaves the mouth. Late viewers receive
    // the current step and the same curve, without per-frame steering packets.
    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf data) {
        path.write(data);
        data.writeVarInt(steps);
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf data) {
        path = Fan.read(data);
        steps = data.readVarInt();
    }

    public double distance(float partial) {
        return Math.clamp((steps - 1 + partial) * Fan.SPEED, 0, Fan.RANGE);
    }

    public Vec3 at(double distance) {
        return path == null ? position() : path.at(distance);
    }

    @Override
    public void tick() {
        super.tick();
        if (path == null || isRemoved()) { discard(); return; }
        Vec3 from = position();
        Vec3 to = path.at(++steps * Fan.SPEED);
        setDeltaMovement(to.subtract(from));
        if (level() instanceof ServerLevel level) {
            if (!(getOwner() instanceof ServerPlayer caster) || caster.isRemoved() || caster.level() != level
                    || caster.isSpectator() || !level.hasChunkAt(net.minecraft.core.BlockPos.containing(to))) {
                discard();
                return;
            }
            HitResult hit = OrbSweep.trace(this, from, to, SIZE / 2, SIZE / 2, this::validTarget);
            Vec3 limit = hit == null ? to : hit.getLocation();
            var wet = level.clip(new ClipContext(from, limit, ClipContext.Block.COLLIDER, ClipContext.Fluid.WATER, this));
            if (isInWater() || wet.getType() != HitResult.Type.MISS &&
                    level.getFluidState(wet.getBlockPos()).is(FluidTags.WATER)) {
                puff(level, isInWater() ? from : wet.getLocation(), true);
                discard();
                return;
            }
            if (hit != null && !EventHooks.onProjectileImpact(this, hit)) {
                setPos(hit.getLocation());
                hitTargetOrDeflectSelf(hit);
                puff(level, hit.getLocation(), false);
                discard();
                return;
            }
        }
        setPos(to);
        if (steps * Fan.SPEED >= Fan.RANGE) discard();
    }

    private boolean validTarget(Entity e) {
        if (!(e instanceof LivingEntity target) || !target.isAlive() || !canHitEntity(e) || e.isSpectator()) return false;
        if (!(getOwner() instanceof ServerPlayer caster) || e == caster || caster.isAlliedTo(e)) return false;
        if (target instanceof TamableAnimal pet && pet.isOwnedBy(caster)) return false;
        return !(target instanceof Player p) || (!p.isCreative() && caster.canHarmPlayer(p));
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(hit.getEntity() instanceof LivingEntity target) || target.fireImmune()) return;
        if (target.hurt(JutsuDamage.source(level(), this, getOwner()), DAMAGE)) {
            target.igniteForSeconds(BURN_SECONDS);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (getOwner() instanceof ServerPlayer caster) Kindle.at(caster, hit);
    }

    private static void puff(ServerLevel level, Vec3 point, boolean wet) {
        level.sendParticles(ParticleTypes.SMOKE, point.x, point.y, point.z, wet ? 6 : 3, .10, .13, .10, .025);
        if (!wet) level.sendParticles(ParticleTypes.SMALL_FLAME, point.x, point.y, point.z, 7, .12, .10, .12, .055);
        level.playSound(null, point.x, point.y, point.z, wet ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.FIRE_AMBIENT,
                SoundSource.PLAYERS, wet ? .23f : .32f, wet ? 1.7f : 1.2f);
    }
}
