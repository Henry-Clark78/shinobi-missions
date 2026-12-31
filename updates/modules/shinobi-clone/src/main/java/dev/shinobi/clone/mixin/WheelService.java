package dev.shinobi.clone.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.shinobi.clone.Clones;
import dev.shinobi.clone.Rules;
import dev.shinobi.clone.Summons;
import dev.shinobi.motion.SummonContact;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import shinobi.jutsu.Jutsu;
import shinobi.jutsu.JutsuPlayerData;
import shinobi.jutsu.JutsuService;

@Mixin(value = JutsuService.class, remap = false)
abstract class WheelService {
    @ModifyConstant(method = {"bind", "selectSlot"}, constant = @Constant(intValue = 5), require = 2, allow = 2)
    private static int shadow$slots(int old) { return Rules.SLOTS; }

    @ModifyConstant(method = "bind", constant = @Constant(stringValue = "槽位只能是 1~5"))
    private static String shadow$bounds(String old) { return "槽位只能是 1~" + Rules.SLOTS; }

    // The base service bills before cast(), discounts with Intellect and can use HP.
    // Clones pay on safe spawn. A summon must remain free even at zero chakra.
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lshinobi/core/Shinobi;spend(Lnet/minecraft/server/level/ServerPlayer;I)Z"))
    private static boolean shadow$deferCost(ServerPlayer player, int cost, Operation<Boolean> original,
                                            @Local Jutsu pending) {
        return Rules.TECHNIQUE.equals(pending.id()) || SummonContact.ID.equals(pending.id())
                || original.call(player, cost);
    }

    // Sneak + cast recalls without a seal, including during the summon cooldown.
    @Inject(method = "requestCast", at = @At("HEAD"), cancellable = true)
    private static void shadow$recall(ServerPlayer player, CallbackInfo ci) {
        if (!player.isAlive() || JutsuService.isCasting(player)) return;
        String id = JutsuPlayerData.slot(player, JutsuPlayerData.selected(player));
        if (Rules.TECHNIQUE.equals(id) && Clones.handleRequest(player)
                || SummonContact.ID.equals(id) && Summons.handleRequest(player)) ci.cancel();
    }
}
