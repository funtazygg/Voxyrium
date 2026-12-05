//? if MC_26_3
package me.cortex.voxy.client.mixin.aetherium;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.cortex.voxy.client.core.VoxyTerrainRendering;
import me.cortex.voxy.client.core.backend.VoxyGraphicsBackend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Aetherium compatibility: submit Voxy's Blaze3D composite while the G-buffer is still
 * available, before Aetherium captures opaque depth and runs its deferred programs.
 * Water is submitted when Aetherium returns from its deferred stage, before vanilla translucency.
 */
@Mixin(targets = "dev.spacebod.aetherium.shaders.engine.ShaderPackEngine", remap = false)
public abstract class MixinAetheriumShaderPackEngine {
    @Inject(method = "afterOpaque", at = @At("HEAD"), remap = false, require = 1)
    private void voxy$renderOpaqueBeforeDeferred(RenderTarget mainTarget, CallbackInfo ci) {
        if (VoxyGraphicsBackend.usesBlaze3dRenderer()) {
            VoxyTerrainRendering.renderOpaque();
        }
    }

    @Inject(method = "afterOpaque", at = @At("RETURN"), remap = false, require = 1)
    private void voxy$renderTranslucentAfterDeferred(RenderTarget mainTarget, CallbackInfo ci) {
        if (VoxyGraphicsBackend.usesBlaze3dRenderer()) {
            VoxyTerrainRendering.renderTranslucent();
        }
    }
}
//? endif
