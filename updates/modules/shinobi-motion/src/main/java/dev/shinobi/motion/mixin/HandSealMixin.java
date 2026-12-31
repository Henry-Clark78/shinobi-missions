package dev.shinobi.motion.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.shinobi.motion.HandSeals;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import shinobi.jutsu.Jutsu;
import shinobi.jutsu.JutsuService;

@Mixin(value = JutsuService.class, remap = false)
abstract class HandSealMixin {
    // Check only after the upstream slot, meditation and cooldown checks, and
    // before the pending cast is created or abilities can send a windup.
    @Inject(method = "requestCast", cancellable = true, at = @At(value = "FIELD",
            target = "Lshinobi/jutsu/JutsuService;WINDUP:Ljava/util/Map;", ordinal = 1))
    private static void motion$begin(ServerPlayer player, CallbackInfo ci, @Local String id) {
        if (HandSeals.blocked(player, id)) {
            HandSeals.explain(player, false);
            ci.cancel();
        }
    }

    // Use the pending technique, even if the player switched the selected spell.
    // This runs before each windup, including the last tick before spending chakra.
    @Inject(method = "tick", cancellable = true, at = @At(value = "INVOKE",
            target = "Lshinobi/jutsu/Jutsu;windup(Lnet/minecraft/server/level/ServerPlayer;I)V"))
    private static void motion$check(ServerPlayer player, CallbackInfo ci, @Local Jutsu technique) {
        if (HandSeals.blocked(player, technique.id())) {
            JutsuService.clear(player);
            HandSeals.explain(player, true);
            ci.cancel();
        }
    }
}
