package dev.shinobi.clone;

import dev.shinobi.abilities.Ability;
import java.util.Comparator;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;

/** A transient ally. Combat uses attributes and a detached weapon, never the player's actual items. */
public final class Shadow extends PathfinderMob {
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(Shadow.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> WEAPON = SynchedEntityData.defineId(Shadow.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> STRIKE = SynchedEntityData.defineId(Shadow.class, EntityDataSerializers.INT);
    private ServerPlayer master;
    private Clones group;
    private Loadout kit = Loadout.FISTS;
    private int side, nextAttack, nextThink, nextPath, contact, sequence, visualStart = -100;
    private LivingEntity committed;
    private boolean throwing;
    private int row;
    private boolean gone;
    private float run, oldRun;

    public Shadow(EntityType<? extends Shadow> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setCanPickUpLoot(false);
        xpReward = 0;
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED,.315).add(Attributes.FOLLOW_RANGE,28)
                .add(Attributes.ATTACK_DAMAGE,3).add(Attributes.STEP_HEIGHT,1);
    }

    @Override protected void registerGoals() { goalSelector.addGoal(0, new FloatGoal(this)); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(OWNER, -1);
        b.define(WEAPON, ItemStack.EMPTY);
        b.define(STRIKE, 0);
    }

    void prepare(Clones team, ServerPlayer p, Vec3 feet, int slot) {
        group = team;
        master = p;
        entityData.set(OWNER, p.getId());
        setLeftHanded(p.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT);
        formationSlot(slot);
        moveTo(feet.x, feet.y, feet.z, p.getYRot(), p.getXRot());
        setYHeadRot(p.getYRot());
        setYBodyRot(p.getYRot());
        nextThink = 5 + (slot*5) % 8;
        nextAttack = 6;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Rules.vitality(p.getMaxHealth()));
        setHealth(getMaxHealth());
        mirror();
    }

    void formationSlot(int slot) {
        side = Landing.side(slot);
        row = slot / 2;
    }

    public Player caster() {
        if (master != null) return master;
        return level().getEntity(entityData.get(OWNER)) instanceof Player p ? p : null;
    }

    public int side() { return side; }
    public ItemStack held() { return entityData.get(WEAPON); }
    public int action() { return entityData.get(STRIKE); }
    public float elapsed(float partial) { return tickCount + partial - visualStart; }
    public float leaning(float partial) { return oldRun + (run - oldRun)*partial; }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STRIKE.equals(key) && level().isClientSide) visualStart = tickCount;
    }

    private void mirror() {
        var choice = Loadout.choose(master,kit);
        if (choice != kit) {
            committed = null;
            kit = choice;
            entityData.set(WEAPON, kit.stack());
        }
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(kit.damage() + Ability.STRENGTH.bonus(master));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(.315 * Ability.SPEED.multiplier(master));
        getAttribute(Attributes.ARMOR).setBaseValue(master.getAttributeValue(Attributes.ARMOR));
        getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(master.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(master.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
    }

    @Override public boolean canBeLeashed() { return false; }
    @Override protected boolean canRide(Entity e) { return false; }
    @Override public boolean canUsePortal(boolean passengers) { return false; }
    @Override public boolean canUseSlot(EquipmentSlot slot) { return false; }
    @Override public ItemStack getItemBySlot(EquipmentSlot slot) {
        if (level().isClientSide) {
            if (slot == EquipmentSlot.MAINHAND) return held();
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && caster() != null)
                return caster().getItemBySlot(slot);
        }
        return super.getItemBySlot(slot);
    }

    @Override public boolean isAlliedTo(Entity e) {
        if (e == this) return true;
        var owner = caster();
        return owner != null && (e == owner || e instanceof Shadow copy && copy.caster() == owner || owner.isAlliedTo(e));
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (gone || amount <= 0 || source.getEntity() != null && isAlliedTo(source.getEntity())) return false;
        return super.hurt(source, amount);
    }

    @Override protected float getDamageAfterMagicAbsorb(DamageSource source, float incoming) {
        float damage = super.getDamageAfterMagicAbsorb(source, incoming);
        if (master == null || damage <= 0 || source.is(DamageTypeTags.BYPASSES_EFFECTS)
                || source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)) return damage;
        // Read passive protection only. No armor damage or equipment callbacks on the original player.
        float protection = EnchantmentHelper.getDamageProtection(master.serverLevel(), master, source);
        if (protection <= 0) return damage;
        float reduced = CombatRules.getDamageAfterMagicAbsorb(damage, protection);
        damageContainers.peek().setReduction(DamageContainer.Reduction.ENCHANTMENTS, damage - reduced);
        return reduced;
    }

    @Override public void die(DamageSource source) { disperse(); }

    public void disperse() {
        if (gone || level().isClientSide) return;
        gone = true;
        if (!isRemoved()) Smoke.burst(this, false);
        if (group != null) group.departed(this);
        if (!isRemoved()) discard();
    }

    @Override public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!level().isClientSide && !gone) disperse();
    }

    @Override public void tick() {
        if (level().isClientSide) {
            oldRun = run;
            run = Math.clamp(run + (isSprinting() ? .21f : -.24f), 0, 1);
        } else {
            if (master == null || master.isRemoved() || !master.isAlive() || master.isSpectator()
                    || master.level() != level() || tickCount >= Rules.LIFE || distanceToSqr(master) > 36*36) {
                disperse();
                return;
            }
            if (tickCount % 4 == 0) mirror();
        }
        super.tick();
    }

    private LivingEntity target() {
        if (threat(master.getLastHurtByMob()) && master.tickCount-master.getLastHurtByMobTimestamp() < 100)
            return master.getLastHurtByMob();
        if (threat(master.getLastHurtMob()) && master.tickCount-master.getLastHurtMobTimestamp() < 100)
            return master.getLastHurtMob();
        return level().getEntitiesOfClass(Mob.class, master.getBoundingBox().inflate(Rules.REACH,10,Rules.REACH), this::threat)
                .stream().min(Comparator.comparingDouble(m ->
                        distanceToSqr(m) + .55*master.distanceToSqr(m) - (m.getTarget()==master ? 160 : 0)))
                .orElse(null);
    }

    public boolean hostile(Entity entity) {
        if (!(entity instanceof Mob m) || !m.isAlive() || m.isSpectator() || isAlliedTo(m)
                || m instanceof Shadow || m instanceof TamableAnimal pet && pet.isTame()
                || m.level() != level() || master == null || gone) return false;
        if (m instanceof NeutralMob && m.getTarget() != master && m.getTarget() != this
                && !(m.getTarget() instanceof Shadow other && other.caster() == master)) return false;
        return m instanceof Enemy || m.getType().getCategory() == MobCategory.MONSTER;
    }

    private boolean threat(LivingEntity target) {
        return hostile(target) && target.distanceToSqr(master) <= Rules.REACH*Rules.REACH
                && distanceToSqr(target) <= 26*26 && getSensing().hasLineOfSight(target);
    }

    private void path(Vec3 aim, double speed) {
        if (tickCount < nextPath) return;
        nextPath = tickCount + 6;
        getNavigation().moveTo(aim.x, aim.y, aim.z, speed);
    }

    private void follow() {
        float yaw = master.getYRot();
        Vec3 point = master.position().add(Landing.right(yaw).scale(side * Landing.width(row)))
                .subtract(Landing.forward(yaw).scale((master.isSprinting() ? 1.55 : .66) + row * Landing.ROW_SPACING));
        double distance = distanceToSqr(point);
        setSprinting(distance > 16);
        if (distance > 2.35) path(point, distance > 16 ? 1.27 : 1.0);
        else {
            getNavigation().stop();
            getLookControl().setLookAt(master.getEyePosition().add(master.getLookAngle().scale(10)));
        }
    }

    void credit(Mob victim) {
        group.recordHit();
        if (victim.isAlive() && (victim.getTarget() == null || victim.getTarget() == master)) victim.setTarget(this);
    }

    private void hit(LivingEntity victim) {
        if (!(victim instanceof Mob mob) || !threat(victim)) return;
        if (Loadout.choose(master, kit) != kit) return;
        double distance = distanceTo(mob);
        if (throwing && distance > Rules.STRIKE_RANGE) {
            EchoTool.launch(this, mob, kit);
            return;
        }
        if (distance > Rules.STRIKE_RANGE) return;
        var damage = new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.PLAYER_ATTACK), this, master);
        float power = (float)getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (!kit.stack().isEmpty()) power = EnchantmentHelper.modifyDamage(master.serverLevel(), kit.stack(), mob, damage, power);
        if (mob.hurt(damage, power)) {
            credit(mob);
            playSound(kit.stack().isEmpty() ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_STRONG,
                    .53f, 1.03f + random.nextFloat()*.14f);
        }
    }

    private void engage(LivingEntity victim, double distance) {
        boolean ranged = kit.ranged() && distance > Rules.STRIKE_RANGE && distance <= (kit.bow() ? 21 : 15);
        if (distance <= Rules.STRIKE_RANGE || ranged) {
            getNavigation().stop();
            setSprinting(false);
            if (committed == null && tickCount >= nextAttack && (ranged || victim.invulnerableTime <= 13)) {
                throwing = ranged;
                committed = victim;
                contact = tickCount + (ranged && kit.bow() ? 10 : 3);
                nextAttack = tickCount + (ranged ? (kit.bow() ? 28 : 21) : Rules.interval(kit.speed(), Ability.TAIJUTSU.multiplier(master)));
                entityData.set(STRIKE, (++sequence)*(ranged ? -1 : 1));
                swing(InteractionHand.MAIN_HAND);
            }
            return;
        }
        setSprinting(distance > 4);
        Vec3 to = victim.position().subtract(master.position());
        Vec3 lateral = new Vec3(-to.z,0,to.x).normalize().scale(side * Math.clamp((distance-1.55)*.38,0,2.25));
        path(victim.position().add(lateral), distance > 4 ? 1.19 : 1.04);
    }

    @Override protected void customServerAiStep() {
        if (gone || master == null) return;
        if (committed != null && tickCount >= contact) {
            var victim = committed;
            committed = null;
            hit(victim);
        }
        LivingEntity victim = getTarget();
        if (victim != null && !threat(victim)) {
            setTarget(null);
            victim = null;
        }
        if (tickCount >= nextThink) {
            nextThink = tickCount + 8;
            if (victim == null || master.getLastHurtByMob() != null || master.getLastHurtMob() != null) {
                var preferred = target();
                if (preferred != null && preferred != victim) {
                    setTarget(preferred);
                    victim = preferred;
                    nextPath = 0;
                }
            }
        }
        if (victim == null) { follow(); return; }
        getLookControl().setLookAt(victim, 45, 45);
        engage(victim,distanceTo(victim));
    }
}
