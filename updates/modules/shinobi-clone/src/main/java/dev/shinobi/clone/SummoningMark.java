package dev.shinobi.clone;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** A temporary decal anchor. No collision, hit target, block changes or saved data. */
public final class SummoningMark extends Entity {
    public static final float SIZE = 4;
    public static final int DRAW = 6, HOLD = 7, FADE = 8;
    private int released = -1;

    public SummoningMark(EntityType<? extends SummoningMark> type, Level world) {
        super(type, world);
        noPhysics = true;
        setNoGravity(true);
    }

    void release() { released = tickCount; }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && (tickCount >= 40 || released >= 0 && tickCount >= released + HOLD + FADE)) discard();
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
