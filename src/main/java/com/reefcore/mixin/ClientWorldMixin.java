package com.reefcore.mixin;

import com.reefcore.WorldEffects;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {
    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void reefclient$changeWorldSky(Vec3d cameraPos, float tickDelta, CallbackInfoReturnable<Vec3d> cir) {
        int argb = WorldEffects.skyTint();
        if (argb == 0) return;
        Vec3d vanilla = cir.getReturnValue();
        double r = ((argb >> 16) & 255) / 255.0;
        double g = ((argb >> 8) & 255) / 255.0;
        double b = (argb & 255) / 255.0;
        cir.setReturnValue(new Vec3d(
                vanilla.x * 0.35 + r * 0.65,
                vanilla.y * 0.35 + g * 0.65,
                vanilla.z * 0.35 + b * 0.65));
    }
}
