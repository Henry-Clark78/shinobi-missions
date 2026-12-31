package dev.shinobi.clone.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.shinobi.clone.Shadow;
import dev.shinobi.clone.PactWolf;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
abstract class TeamGuard {
    // Also let existing techniques, which ask the player about the target, recognize their own clones.
    @ModifyReturnValue(method = "isAlliedTo(Lnet/minecraft/world/entity/Entity;)Z", at = @At("RETURN"))
    private boolean shadow$ownTeam(boolean allied, Entity target) {
        return allied || target instanceof Shadow copy && copy.caster() == (Object)this
                || target instanceof PactWolf wolf && wolf.getOwner() == (Object)this;
    }
}
