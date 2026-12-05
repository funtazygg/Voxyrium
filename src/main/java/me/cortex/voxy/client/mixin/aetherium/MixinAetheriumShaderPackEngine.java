//? if MC_26_3
package me.cortex.voxy.client.mixin.aetherium;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.cortex.voxy.client.compat.AetheriumCompat;
import me.cortex.voxy.client.core.VoxyTerrainRendering;
import me.cortex.voxy.client.core.backend.VoxyGraphicsBackend;
import me.cortex.voxy.common.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Aetherium compatibility: Voxy's current renderer produces a colour/depth composite, not a
 * complete shader-pack G-buffer surface (normal, material and lighting data). Feeding that
 * composite into gbuffers makes deferred packs treat the LODs as incomplete terrain. Render
 * it after Aetherium's final composite instead; Voxy still depth-tests against the vanilla
 * scene, while the pack's final colour remains untouched underneath it.
 */
@Mixin(targets = "dev.spacebod.aetherium.shaders.engine.ShaderPackEngine", remap = false)
public abstract class MixinAetheriumShaderPackEngine {
    @Unique private boolean voxy$renderAfterPackComposite;
    @Unique private static boolean voxy$loggedLateComposite;

    /** Capture the active world-pack state before afterHand() clears worldActive. */
    @Inject(method = "afterHand", at = @At("HEAD"), remap = false, require = 1)
    private void voxy$capturePackFrame(RenderTarget mainTarget, CallbackInfo ci) {
        voxy$renderAfterPackComposite = VoxyGraphicsBackend.usesBlaze3dRenderer()
                && AetheriumCompat.isShaderPackActive();
    }

    /** Aetherium has finished deferred + composite + final; mainTarget now contains the final pack image. */
    @Inject(method = "afterHand", at = @At("RETURN"), remap = false, require = 1)
    private void voxy$renderAfterPackComposite(RenderTarget mainTarget, CallbackInfo ci) {
        if (!voxy$renderAfterPackComposite) {
            return;
        }
        voxy$renderAfterPackComposite = false;

        VoxyTerrainRendering.renderOpaque(mainTarget);
        VoxyTerrainRendering.renderTranslucent(mainTarget);

        if (!voxy$loggedLateComposite) {
            voxy$loggedLateComposite = true;
            Logger.info("Aetherium Voxy composite: submitted after shader-pack final pass; depth-tested against the vanilla scene");
        }
    }
}
//? endif
