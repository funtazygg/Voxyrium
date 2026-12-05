//? if MC_26_3
package me.cortex.voxy.client.mixin.aetherium;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import me.cortex.voxy.client.core.VoxyTerrainRendering;
import me.cortex.voxy.client.core.backend.VoxyGraphicsBackend;
import java.util.Map;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import me.cortex.voxy.common.Logger;

/**
 * Aetherium compatibility: submit Voxy's Blaze3D composite while the G-buffer is still
 * available, before Aetherium captures opaque depth and runs its deferred programs.
 * Water is submitted when Aetherium returns from its deferred stage, before vanilla translucency.
 */
@Mixin(targets = "dev.spacebod.aetherium.shaders.engine.ShaderPackEngine", remap = false)
public abstract class MixinAetheriumShaderPackEngine {
    @Shadow @Final
    private Map<CompiledRenderPipeline, RenderPipeline> compiledToVanilla;

    // These are frame-hot hooks. Keep the diagnostics to one line per pass type,
    // rather than emitting four lines for every Voxy composite on every frame.
    @Unique private static boolean voxy$loggedOpaqueRedirect;
    @Unique private static boolean voxy$loggedTranslucentRedirect;
    @Unique private static boolean voxy$loggedOpaquePipeline;
    @Unique private static boolean voxy$loggedTranslucentPipeline;

    @Inject(method = "afterOpaque", at = @At("HEAD"), remap = false, require = 1)
    private void voxy$renderOpaqueBeforeDeferred(RenderTarget mainTarget, CallbackInfo ci) {
        if (VoxyGraphicsBackend.usesBlaze3dRenderer()) {
            VoxyTerrainRendering.renderOpaque(mainTarget);
        }
    }

    @Inject(method = "afterOpaque", at = @At("RETURN"), remap = false, require = 1)
    private void voxy$renderTranslucentAfterDeferred(RenderTarget mainTarget, CallbackInfo ci) {
        if (VoxyGraphicsBackend.usesBlaze3dRenderer()) {
            VoxyTerrainRendering.renderTranslucent(mainTarget);
        }
    }

    /** Runtime trace: did RenderPearl redirect the final Voxy composite into Aetherium's G-buffer? */
    @Inject(method = "redirect", at = @At("RETURN"), remap = false, require = 0)
    private void voxy$traceCompositeRedirect(RenderPassDescriptor descriptor,
                                               CallbackInfoReturnable<RenderPassDescriptor> cir) {
        String label = descriptor.label().get();
        boolean translucent = label.equals("Voxy Blaze3D translucent composite");
        boolean opaque = label.equals("Voxy Blaze3D opaque composite");
        if ((opaque && !voxy$loggedOpaqueRedirect) || (translucent && !voxy$loggedTranslucentRedirect)) {
            if (opaque) voxy$loggedOpaqueRedirect = true;
            if (translucent) voxy$loggedTranslucentRedirect = true;
            RenderPassDescriptor redirected = cir.getReturnValue();
            Logger.info("Aetherium Voxy G-buffer redirect: " + label
                    + ", redirected=" + (redirected != descriptor)
                    + ", colorAttachments=" + redirected.colorAttachments().size());
        }
    }

    /** Confirms that Aetherium recognised and widened Voxy's fullscreen composite pipeline. */
    @Inject(method = "substitute", at = @At("RETURN"), remap = false, require = 0)
    private void voxy$traceCompositePipeline(CompiledRenderPipeline pipeline,
                                               CallbackInfoReturnable<CompiledRenderPipeline> cir) {
        RenderPipeline source = compiledToVanilla.get(pipeline);
        if (source != null && "voxy".equals(source.getLocation().getNamespace())
                && source.getLocation().getPath().contains("composite")) {
            boolean translucent = source.getLocation().getPath().contains("translucent_composite");
            boolean alreadyLogged = translucent ? voxy$loggedTranslucentPipeline : voxy$loggedOpaquePipeline;
            if (!alreadyLogged) {
                if (translucent) voxy$loggedTranslucentPipeline = true;
                else voxy$loggedOpaquePipeline = true;
                Logger.info("Aetherium Voxy pipeline substitute: " + source.getLocation()
                        + ", substituted=" + (cir.getReturnValue() != pipeline));
            }
        }
    }
}
//? endif
