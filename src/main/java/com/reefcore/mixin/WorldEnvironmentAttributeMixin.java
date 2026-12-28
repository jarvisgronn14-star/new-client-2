package com.reefcore.mixin;

import com.reefcore.WorldEffects;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.attribute.WeightedAttributeList;
import net.minecraft.world.attribute.WorldEnvironmentAttributeAccess;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldEnvironmentAttributeAccess.class)
public abstract class WorldEnvironmentAttributeMixin {
    @Inject(
            method = "getAttributeValue(Lnet/minecraft/world/attribute/EnvironmentAttribute;Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/world/attribute/WeightedAttributeList;)Ljava/lang/Object;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void reefclient$changeWorldSky(EnvironmentAttribute<?> attribute, Vec3d pos,
                                             WeightedAttributeList pool,
                                             CallbackInfoReturnable<Object> cir) {
        int sky = WorldEffects.skyTint();
        int fog = WorldEffects.fogTint();
        int horizon = WorldEffects.horizonTint();
        if (sky != 0 && attribute == EnvironmentAttributes.SKY_COLOR_VISUAL) {
            cir.setReturnValue(sky & 0xFFFFFF);
        } else if (fog != 0 && attribute == EnvironmentAttributes.FOG_COLOR_VISUAL) {
            cir.setReturnValue(fog & 0xFFFFFF);
        } else if (horizon != 0 && attribute == EnvironmentAttributes.SUNRISE_SUNSET_COLOR_VISUAL) {
            cir.setReturnValue(horizon & 0xFFFFFF);
        }
    }
}
