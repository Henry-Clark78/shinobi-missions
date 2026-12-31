package dev.shinobi.clone;

import dev.shinobi.tools.ToolKind;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;

/** A single, detached display stack. No container, no inventory transfers, no Item.use. */
record Loadout(ItemStack stack, float damage, double speed, ToolKind throwing) {
    static final Loadout FISTS = new Loadout(ItemStack.EMPTY, 3, 1.38, null);
    boolean bow() { return stack.is(Items.BOW) || stack.is(Items.CROSSBOW); }
    boolean ranged() { return throwing != null || bow(); }

    private static final class Value {
        final double base;
        double added, relative, factor = 1;
        Value(double base) { this.base = base; }
        void add(AttributeModifier m) {
            switch (m.operation()) {
                case ADD_VALUE -> added += m.amount();
                case ADD_MULTIPLIED_BASE -> relative += m.amount();
                case ADD_MULTIPLIED_TOTAL -> factor *= 1 + m.amount();
            }
        }
        double value() { return (base + added) * (1 + relative) * factor; }
    }

    private static boolean hasArrow(ServerPlayer p, ItemStack weapon) {
        var charged = weapon.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        if (!charged.isEmpty()) return charged.getItems().stream().allMatch(i -> i.is(ItemTags.ARROWS));
        if (p.getOffhandItem().is(ItemTags.ARROWS)) return true;
        for (ItemStack slot : p.getInventory().items) if (slot.is(ItemTags.ARROWS)) return true;
        return false;
    }

    private static Loadout inspect(ServerPlayer p, ItemStack item) {
        if (item.isEmpty() || item.isDamageableItem() && item.getDamageValue() >= item.getMaxDamage()) return null;
        if (item.is(ToolKind.KUNAI.item())) return new Loadout(item, 5, 1.65, ToolKind.KUNAI);
        if (item.is(ToolKind.SHURIKEN.item())) return new Loadout(item, 3, 1.38, ToolKind.SHURIKEN);
        if (item.is(Items.BOW) || item.is(Items.CROSSBOW)) {
            return hasArrow(p, item) ? new Loadout(item, 3, 1.38, null) : null;
        }
        Value power = new Value(1), rate = new Value(4);
        item.forEachModifier(EquipmentSlot.MAINHAND, (attr, modifier) -> {
            if (attr.equals(Attributes.ATTACK_DAMAGE)) power.add(modifier);
            if (attr.equals(Attributes.ATTACK_SPEED)) rate.add(modifier);
        });
        return power.value() > 1 ? new Loadout(item, (float)power.value(), rate.value(), null) : null;
    }

    private double score() {
        if (throwing != null) return throwing.damage;
        if (bow()) return stack.is(Items.CROSSBOW) ? 7 : 6;
        return damage * Math.clamp(speed, .4, 2) + damage * .25;
    }

    static Loadout choose(ServerPlayer player, Loadout last) {
        Loadout chosen = inspect(player,player.getMainHandItem());
        if (chosen == null) {
            chosen = inspect(player,player.getOffhandItem());
            for (ItemStack stack : player.getInventory().items) {
                var option = inspect(player,stack);
                if (option != null && (chosen == null || option.score() > chosen.score())) chosen = option;
            }
        }
        if (chosen == null) return FISTS;
        if (ItemStack.isSameItemSameComponents(last.stack,chosen.stack)) return last;
        return new Loadout(chosen.stack.copyWithCount(1), chosen.damage, chosen.speed, chosen.throwing);
    }
}
