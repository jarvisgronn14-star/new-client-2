package com.reefcore.mixin;

import com.reefcore.WorldEffects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Applies the actual translucent entity pipeline to player skins for Glass Shimmer. */
@Mixin(LivingEntityRenderer.class)
public abstract class PlayerGlassMaterialMixin {
    @Shadow public abstract Identifier getTexture(LivingEntityRenderState state);

    private boolean fishlad$glassApplies(PlayerEntityRenderState state) {
        if (!WorldEffects.playerFxEnabled || WorldEffects.playerFxStyle != 0 || state.invisible) return false;
        MinecraftClient client = MinecraftClient.getInstance();
        return client.player != null && (WorldEffects.playerFxSelf || state.id != client.player.getId());
    }

    @Inject(method = "getRenderLayer", at = @At("RETURN"), cancellable = true)
    private void fishlad$useGlassLayer(LivingEntityRenderState state, boolean showBody,
                                       boolean translucent, boolean showOutline,
                                       CallbackInfoReturnable<RenderLayer> cir) {
        if (!(state instanceof PlayerEntityRenderState playerState) || !showBody || showOutline
                || !fishlad$glassApplies(playerState) || cir.getReturnValue() == null) return;
        cir.setReturnValue(RenderLayers.entityTranslucent(getTexture(state)));
    }

    @Inject(method = "getMixColor", at = @At("RETURN"), cancellable = true)
    private void fishlad$tintGlassMaterial(LivingEntityRenderState state,
                                            CallbackInfoReturnable<Integer> cir) {
        if (!(state instanceof PlayerEntityRenderState playerState) || !fishlad$glassApplies(playerState)
                || playerState.hurt) return;
        cir.setReturnValue((0xB8 << 24) | (WorldEffects.playerFxTint() & 0xFFFFFF));
    }
}
