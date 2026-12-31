package dev.shinobi.abilities.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.shinobi.abilities.Windup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Preserve the original spiral's total turns. Its radius must never become negative. */
@Mixin(targets = "shinobi.jutsu.BlastWaveJutsu", remap = false)
abstract class BlastChargeMixin {
    @ModifyExpressionValue(method = "windup", at = @At(value = "CONSTANT", args = "doubleValue=10.0"))
    private double abilities$duration(double original) {
        return Windup.ticksFor("blast_wave");
    }

    @ModifyExpressionValue(method = "windup", at = @At(value = "CONSTANT", args = "doubleValue=0.95"))
    private double abilities$turnRate(double original) {
        return original * 10.0 / Windup.ticksFor("blast_wave");
    }
}
