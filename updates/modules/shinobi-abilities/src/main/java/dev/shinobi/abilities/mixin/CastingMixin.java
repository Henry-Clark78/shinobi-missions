package dev.shinobi.abilities.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.shinobi.abilities.Ability;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import dev.shinobi.abilities.Windup;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import shinobi.jutsu.Jutsu;
import shinobi.jutsu.JutsuService;

@Mixin(value = JutsuService.class, remap = false)
abstract class CastingMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE",
            target = "Lshinobi/jutsu/Jutsu;chakraCost()I"))
    private static int abilities$cost(int cost, ServerPlayer player) {
        return Ability.cost(player, cost);
    }

    @Inject(method = "requestCast", at = @At("TAIL"))
    private static void abilities$start(ServerPlayer player, CallbackInfo ci, @Local String id) {
        player.setData(Windup.ACTIVE, Windup.begin(player, id));
    }

    // All exits from the upstream pending-cast map, including meditation and interruptions.
    @Inject(method = {"tick", "interrupt", "clear"}, at = @At(value = "INVOKE",
            target = "Ljava/util/Map;remove(Ljava/lang/Object;)Ljava/lang/Object;"))
    private static void abilities$finish(ServerPlayer player, CallbackInfo ci) {
        if (player.hasData(Windup.ACTIVE)) player.removeData(Windup.ACTIVE);
    }

    // The original module uses two ten-tick constants. Keep both the pending
    // counter and elapsed time in sync, including the first windup call at 0.
    @ModifyExpressionValue(method = "requestCast", at = @At(value = "CONSTANT", args = "intValue=10"))
    private static int abilities$duration(int original, @Local String id) {
        return Windup.ticksFor(id);
    }

    @ModifyExpressionValue(method = "tick", at = @At(value = "CONSTANT", args = "intValue=10"))
    private static int abilities$elapsedBase(int original, @Local Jutsu technique) {
        return Windup.ticksFor(technique.id());
    }
}
