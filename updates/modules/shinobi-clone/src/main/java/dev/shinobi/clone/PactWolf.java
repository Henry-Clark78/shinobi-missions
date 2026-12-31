package dev.shinobi.clone;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Temporary wolf with vanilla movement, model, health and melee reach. */
public final class PactWolf extends Wolf {
    private static final EntityDataAccessor<Long> ARRIVAL =
            SynchedEntityData.defineId(PactWolf.class, EntityDataSerializers.LONG);
    private ServerPlayer summoner;
    private boolean gone;

    public PactWolf(EntityType<? extends PactWolf> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setCanPickUpLoot(false);
        xpReward = 0;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(ARRIVAL, -100L);
    }

    public boolean emerging() {
        return level().getGameTime()-entityData.get(ARRIVAL) < 3;
    }

    void bind(ServerPlayer p) {
        summoner = p;
        setOwnerUUID(p.getUUID());
        setTame(true, true);
        setOrderedToSit(false);
    }

    void arrive(Vec3 feet, float yaw) {
        entityData.set(ARRIVAL,level().getGameTime());
        getNavigation().stop();
        setTarget(null);
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
        moveTo(feet.x, feet.y, feet.z, yaw, 0);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new LeapAtTargetGoal(this,.38f));
        goalSelector.addGoal(3, new MeleeAttackGoal(this,1.13,true));
        goalSelector.addGoal(4, new FollowOwnerGoal(this,1.16,4f,1.65f));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this,Player.class,8f));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this,Mob.class,6,true,false,this::canAttack));
    }

    @Override public boolean canAttack(LivingEntity target) {
        if (summoner == null || gone || !(target instanceof Mob enemy) || !enemy.isAlive()
                || enemy instanceof Shadow || enemy instanceof TamableAnimal pet && pet.isTame()
                || enemy.level() != level() || enemy.distanceToSqr(summoner) > 14*14
                || !(enemy instanceof Enemy || enemy.getType().getCategory() == MobCategory.MONSTER)) return false;
        if (enemy instanceof NeutralMob && enemy.getTarget() != this && enemy.getTarget() != summoner
                && !(enemy.getTarget() instanceof Shadow copy && copy.caster() == summoner)) return false;
        return !isAlliedTo(enemy) && super.canAttack(enemy) && wantsToAttack(enemy,summoner);
    }

    @Override public boolean doHurtTarget(Entity victim) {
        if (!(victim instanceof LivingEntity target) || !canAttack(target)) return false;
        // Attribute kills to the actual player for the mission system. The direct attacker is still the wolf.
        var damage = new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.PLAYER_ATTACK), this, summoner);
        return target.hurt(damage,(float)getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    @Override public void tick() {
        if (!level().isClientSide) {
            if (summoner == null || summoner.isRemoved() || !summoner.isAlive()
                    || summoner.level() != level() || summoner.isSpectator()) {
                depart();
                return;
            }
            if (getTarget() != null && (!canAttack(getTarget()) || distanceToSqr(summoner)>16*16)) setTarget(null);
        }
        super.tick();
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (gone || source.getEntity() != null && isAlliedTo(source.getEntity())) return false;
        return super.hurt(source,amount);
    }

    @Override public void die(DamageSource damage) { depart(); }

    void depart() {
        if (level().isClientSide || gone) return;
        gone = true;
        if (summoner != null) Summons.departed(summoner,this);
        if (!isRemoved()) {
            Smoke.wolf(this, false);
            discard();
        }
    }

    @Override public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        depart();
    }

    // Never let a temporary companion consume or carry the player's permanent items.
    @Override public InteractionResult mobInteract(Player p, InteractionHand hand) { return InteractionResult.FAIL; }
    @Override public boolean canBeLeashed() { return false; }
    @Override protected boolean canRide(Entity vehicle) { return false; }
    @Override public boolean canUsePortal(boolean passengers) { return false; }
    @Override public boolean canUseSlot(EquipmentSlot slot) { return false; }
    @Override public boolean isFood(ItemStack item) { return false; }
    @Override public boolean canMate(Animal other) { return false; }
}
