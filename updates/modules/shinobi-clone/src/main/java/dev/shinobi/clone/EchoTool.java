package dev.shinobi.clone;

import dev.shinobi.tools.ThrownTool;
import dev.shinobi.tools.ToolKind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/** Original projectiles handle rendering, gravity and drag. Echoes never embed, bounce or drop. */
public final class EchoTool {
    private static final String TAG = "shinobi_clone.echo";
    private EchoTool() {}

    static void launch(Shadow copy, Mob target, Loadout kit) {
        if (!kit.ranged()) return;
        ToolKind kind = kit.throwing();
        boolean crossbow = kit.stack().is(Items.CROSSBOW);
        float speed = kind != null ? kind.speed : crossbow ? 3.15f : 2.94f;
        // Always fire an inert physical arrow, even with tipped arrows or special ammunition.
        AbstractArrow arrow = kind == null
                ? new Arrow(copy.level(), copy, new ItemStack(Items.ARROW), kit.stack().copy())
                : new ThrownTool(kind.projectile(), copy.level());
        arrow.setOwner(copy);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.addTag(TAG);
        arrow.setPos(copy.getEyePosition().add(0,-.14,0));
        double travel = arrow.distanceTo(target) / speed;
        Vec3 aim = target.getBoundingBox().getCenter().add(target.getDeltaMovement().multiply(travel,0,travel))
                .subtract(arrow.position()).add(0,.025*travel*Math.max(0, travel-1),0);
        arrow.shoot(aim.x, aim.y, aim.z, speed,.30f);
        if (copy.level().addFreshEntity(arrow)) {
            if (kind != null) copy.playSound(kind == ToolKind.SHURIKEN ? SoundEvents.SNOWBALL_THROW : SoundEvents.TRIDENT_THROW.value(),.48f,1.43f);
            else copy.playSound(crossbow ? SoundEvents.CROSSBOW_SHOOT : SoundEvents.ARROW_SHOOT, .65f,1.12f);
        }
    }

    public static boolean projected(AbstractArrow tool) { return tool.getTags().contains(TAG); }

    static void impact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof AbstractArrow shot) || !(shot.level() instanceof ServerLevel level)
                || !projected(shot)) return;
        event.setCanceled(true);
        if (shot.getOwner() instanceof Shadow copy && event.getRayTraceResult() instanceof EntityHitResult hit
                && hit.getEntity() instanceof Mob mob && copy.hostile(mob)) {
            var source = shot instanceof ThrownTool ? shot.damageSources().thrown(shot, copy.caster())
                    : shot.damageSources().arrow(shot, copy.caster());
            float damage;
            if (shot instanceof ThrownTool tool) damage = tool.kind().damage;
            else {
                float base = (float)shot.getBaseDamage();
                if (shot.getWeaponItem() != null)
                    base = EnchantmentHelper.modifyDamage(level, shot.getWeaponItem(), mob, source, base);
                damage = (float)Math.ceil(base*shot.getDeltaMovement().length());
            }
            if (mob.hurt(source, damage)) {
                copy.credit(mob);
                shot.playSound(shot instanceof ThrownTool ? SoundEvents.TRIDENT_HIT : SoundEvents.ARROW_HIT,.56f,1.37f);
            }
        }
        shot.discard();
    }
}
