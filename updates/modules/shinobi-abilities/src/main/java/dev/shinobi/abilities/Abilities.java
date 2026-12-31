package dev.shinobi.abilities;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import shinobi.core.Shinobi;
import shinobi.jutsu.JutsuDamage;

import java.util.WeakHashMap;

@Mod(Abilities.ID)
public final class Abilities {
    public static final String ID = "shinobi_abilities";
    private final WeakHashMap<ServerPlayer, Double> stamina = new WeakHashMap<>();

    public Abilities(IEventBus bus) {
        DeferredRegister<Attribute> attributes = DeferredRegister.create(Registries.ATTRIBUTE, ID);
        for (Ability ability : Ability.values()) ability.register(attributes);
        attributes.register(bus);
        Windup.register(bus);
        bus.addListener(Abilities::addPlayerAttributes);
        NeoForge.EVENT_BUS.addListener(Abilities::copyStats);
        NeoForge.EVENT_BUS.addListener(Abilities::damage);
        NeoForge.EVENT_BUS.addListener(this::update);
    }

    private static void addPlayerAttributes(EntityAttributeModificationEvent event) {
        for (Ability ability : Ability.values()) event.add(EntityType.PLAYER, ability.attribute());
    }

    private static void copyStats(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        for (Ability ability : Ability.values()) {
            var old = event.getOriginal().getAttribute(ability.attribute());
            event.getEntity().getAttribute(ability.attribute()).load(old.save());
        }
    }

    private static void damage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(JutsuDamage.JUTSU) && event.getSource().getEntity() instanceof ServerPlayer caster) {
            event.setAmount((float) (event.getAmount() * Ability.NINJUTSU.multiplier(caster)));
        }
    }

    private void update(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) return;
        apply(player, Ability.TAIJUTSU, Attributes.ATTACK_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        apply(player, Ability.STRENGTH, Attributes.ATTACK_DAMAGE, AttributeModifier.Operation.ADD_VALUE);
        apply(player, Ability.SPEED, Attributes.MOVEMENT_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

        // A full bar normally skips regen and would never receive a reduced cap.
        double current = Ability.STAMINA.value(player);
        Double previous = stamina.get(player);
        if (previous == null || current != previous) {
            stamina.put(player, current);
            Shinobi.changeChakra(player, 0);
        }
    }

    private static void apply(ServerPlayer player, Ability ability, Holder<Attribute> target,
                              AttributeModifier.Operation operation) {
        var instance = player.getAttribute(target);
        double amount = ability.bonus(player);
        if (operation != AttributeModifier.Operation.ADD_VALUE) amount /= 100;
        var old = instance.getModifier(ability.id);
        if (old != null && old.amount() == amount) return;
        if (amount == 0) {
            if (old != null) instance.removeModifier(ability.id);
        } else {
            instance.addOrUpdateTransientModifier(new AttributeModifier(ability.id, amount, operation));
        }
    }
}
