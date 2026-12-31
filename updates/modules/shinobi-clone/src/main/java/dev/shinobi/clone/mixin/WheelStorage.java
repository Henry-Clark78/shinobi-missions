package dev.shinobi.clone.mixin;

import dev.shinobi.clone.Rules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import shinobi.jutsu.JutsuPlayerData;

@Mixin(value = JutsuPlayerData.class, remap = false)
abstract class WheelStorage {
    @ModifyConstant(method = {"slots(Lnet/minecraft/nbt/CompoundTag;)[Ljava/lang/String;", "writeSlots(Lnet/minecraft/nbt/CompoundTag;[Ljava/lang/String;)V", "selected", "setSelected"},
            constant = @Constant(intValue = 5), require = 4, allow = 4)
    private static int shadow$slots(int old) { return Rules.SLOTS; }
}
