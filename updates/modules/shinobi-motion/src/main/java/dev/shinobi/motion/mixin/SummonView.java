package dev.shinobi.motion.mixin;

import dev.shinobi.motion.ShinobiMotion;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class SummonView {
    @Shadow protected abstract void setPosition(Vec3 pos);
    @Shadow protected abstract void setRotation(float yaw,float pitch,float roll);

    // Dip only the local render camera with the knees. Never write back to the player's aim.
    @Inject(method="setup", at=@At("TAIL"))
    private void motion$plant(BlockGetter world, Entity entity, boolean detached, boolean reverse, float partial, CallbackInfo ci) {
        if (detached || !(entity instanceof LocalPlayer player) || player != Minecraft.getInstance().player) return;
        float progress = ShinobiMotion.kneeling(player);
        if (progress <= 0) return;
        Camera camera = (Camera)(Object)this;
        float pitch = camera.getXRot();
        float dip = Mth.clamp(50 - pitch,0,52);
        setPosition(camera.getPosition().add(0,-.40*progress,0));
        setRotation(camera.getYRot(),pitch+dip*progress,camera.getRoll());
    }
}
