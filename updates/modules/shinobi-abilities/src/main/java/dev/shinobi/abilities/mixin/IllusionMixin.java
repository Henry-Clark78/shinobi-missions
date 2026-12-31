package dev.shinobi.abilities.mixin;

import dev.shinobi.abilities.Ability;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
abstract class IllusionMixin {
    @ModifyVariable(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), argsOnly = true)
    private MobEffectInstance abilities$resist(MobEffectInstance incoming) {
        if (!((Object) this instanceof ServerPlayer player) || incoming.getDuration() <= 0
                || !(incoming.is(MobEffects.BLINDNESS) || incoming.is(MobEffects.DARKNESS))) return incoming;
        double scale = Ability.GENJUTSU.multiplier(player);
        if (scale == 1) return incoming;
        int ticks = Math.max(1, (int) Math.round(incoming.getDuration() * scale));
        var reduced = new MobEffectInstance(incoming.getEffect(), ticks, incoming.getAmplifier(),
                incoming.isAmbient(), incoming.isVisible(), incoming.showIcon());
        reduced.getCures().clear();
        reduced.getCures().addAll(incoming.getCures());
        return reduced;
    }
}
