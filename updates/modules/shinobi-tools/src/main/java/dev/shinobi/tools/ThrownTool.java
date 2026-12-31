package dev.shinobi.tools;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class ThrownTool extends AbstractArrow {
    // Nonzero only while embedded. A late observer needs the entry angle even
    // after vanilla has stopped the arrow and its velocity has been lost.
    private static final EntityDataAccessor<Vector3f> PIN = SynchedEntityData.defineId(
            ThrownTool.class, EntityDataSerializers.VECTOR3);
    private boolean leavingAfterWarp;
    private Vec3 clientSpawn;

    public ThrownTool(EntityType<? extends ThrownTool> type, Level level) {
        super(type, level);
    }

    ThrownTool(ToolKind kind, Player owner, ItemStack stack) {
        super(kind.projectile(), owner, owner.level(), stack.copyWithCount(1), null);
        if (owner.hasInfiniteMaterials()) pickup = Pickup.CREATIVE_ONLY;
    }

    public ToolKind kind() {
        return getType() == NinjaTools.THROWN_KUNAI.get() ? ToolKind.KUNAI : ToolKind.SHURIKEN;
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(kind().item());
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.TRIDENT_HIT_GROUND;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PIN, new Vector3f());
    }

    public boolean embedded() {
        return entityData.get(PIN).lengthSquared() > .01f;
    }

    public Vec3 entryDirection() {
        return new Vec3(entityData.get(PIN));
    }

    public boolean markedBy(Player player) {
        return kind() == ToolKind.KUNAI && isAlive() && pickup != Pickup.DISALLOWED
                && player.level() == level() && ownedBy(player);
    }

    // Sight the visible handle, not the arrow's contact point inside a block.
    public Vec3 handle() {
        return sightPoint(1);
    }

    public Vec3 sightPoint(float partialTick) {
        Vec3 center = getPosition(partialTick);
        return embedded() ? center.subtract(entryDirection().scale(.36)) : center;
    }

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        if (kind() == ToolKind.KUNAI) clientSpawn = position();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        // The first arrow position packet can repeat the spawn point a tick
        // after the client has begun simulating flight. A rewind to the camera
        // makes both model and reticle blink. Keep all real position updates.
        Vec3 spawn = clientSpawn;
        clientSpawn = null;
        if (spawn != null && tickCount > 0 && tickCount <= 3 && !inGround
                && spawn.distanceToSqr(x, y, z) < 1.0e-6 && position().distanceToSqr(spawn) > .04) return;
        super.lerpTo(x, y, z, yaw, pitch, steps);
    }

    // Only an explicit teleport can retrieve a flying knife. Normal contact
    // still uses the arrow's ground and shake checks in playerTouch.
    void catchOnWarp(ServerPlayer player) {
        if (inGround || !markedBy(player) || distanceToSqr(player) > .01) return;
        if (super.tryPickup(player)) {
            player.take(this, 1);
            discard();
        } else {
            // Inventory full. Keep flying without striking the arriving owner.
            leavingAfterWarp = true;
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return !(leavingAfterWarp && ownedBy(target)) && super.canHitEntity(target);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        Vec3 incoming = getDeltaMovement().normalize();
        Vec3 inward = Vec3.atLowerCornerOf(hit.getDirection().getOpposite().getNormal());
        // At a grazing angle let the leading blade catch instead of hiding the
        // entire model inside a wall. The arrow's impact point stays unchanged.
        Vec3 entry = incoming.add(inward.scale(kind() == ToolKind.SHURIKEN ? .85 : .31)).normalize();
        super.onHitBlock(hit);
        entityData.set(PIN, entry.toVector3f());
    }

    @Override
    public void tick() {
        super.tick();
        if (inGround) {
            if (!embedded()) entityData.set(PIN, getLookAngle().toVector3f());
            setDeltaMovement(Vec3.ZERO);
        } else if (embedded()) {
            // Vanilla lets a projectile drop when its support is removed.
            entityData.set(PIN, new Vector3f());
        }
        if (leavingAfterWarp) {
            Entity owner = getOwner();
            leavingAfterWarp = !inGround && owner != null
                    && getBoundingBox().inflate(.35).intersects(owner.getBoundingBox());
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PIN.equals(key) && level().isClientSide) inGround = embedded();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        // Never use AbstractArrow's bounce/drop branch, even on a shield,
        // invulnerability frames or a target which is immune to projectiles.
        if (level().isClientSide) return;
        pickup = Pickup.DISALLOWED;
        Entity target = hit.getEntity();
        Entity owner = getOwner();
        if (owner instanceof LivingEntity living) living.setLastHurtMob(target);
        if (target.hurt(damageSources().thrown(this, owner), kind().damage)) {
            if (kind() == ToolKind.KUNAI && owner instanceof ServerPlayer thrower
                    && target instanceof LivingEntity victim) KunaiMarks.add(thrower, victim);
            playSound(SoundEvents.TRIDENT_HIT, .68f, kind() == ToolKind.SHURIKEN ? 1.6f : 1.2f);
        }
        discard();
    }

    @Override
    protected void onDeflection(Entity deflector, boolean redirected) {
        // Native deflectors (e.g. a breeze) are handled before onHitEntity.
        pickup = Pickup.DISALLOWED;
        discard();
    }

    @Override
    protected boolean tryPickup(Player player) {
        return inGround && !isRemoved() && super.tryPickup(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (leavingAfterWarp) tag.putBoolean("LeavingAfterWarp", true);
        if (inGround && embedded()) {
            Vector3f v = entityData.get(PIN);
            tag.putFloat("PinX", v.x);
            tag.putFloat("PinY", v.y);
            tag.putFloat("PinZ", v.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        leavingAfterWarp = tag.getBoolean("LeavingAfterWarp");
        if (inGround) {
            entityData.set(PIN, new Vector3f(tag.getFloat("PinX"), tag.getFloat("PinY"), tag.getFloat("PinZ")));
        }
    }
}
