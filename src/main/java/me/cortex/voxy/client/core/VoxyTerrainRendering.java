//? if MC_26_3
package me.cortex.voxy.client.core;

import me.cortex.voxy.client.core.backend.VoxyGraphicsBackend;
import me.cortex.voxy.client.core.backend.blaze3d.VoxyBlaze3DProbeRenderer;
import me.cortex.voxy.client.core.util.IrisUtil;
import me.cortex.voxy.client.core.vk.MinecraftVkHost;
import me.cortex.voxy.client.core.vk.MinecraftVkHostAdapter;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform;
import net.caffeinemc.mods.sodium.client.util.GameRendererStorage;
import net.minecraft.client.Minecraft;

/** Render-thread context retained until Minecraft closes its terrain pass in 26.3. */
public final class VoxyTerrainRendering {
    private static ChunkRenderMatrices matrices;
    private static CameraTransform camera;
    private static boolean opaqueRendered;

    public static void capture(ChunkRenderMatrices matrices, double x, double y, double z) {
        VoxyTerrainRendering.matrices = matrices;
        camera = new CameraTransform(x, y, z);
        opaqueRendered = false;
    }

    public static boolean needsSeparateTerrainPass() {
        return matrices != null && !IrisUtil.irisShadowActive()
                && (VoxyGraphicsBackend.usesBlaze3dRenderer() || VoxyGraphicsBackend.usesNativeVulkanRenderer());
    }

    public static void renderOpaque() {
        renderOpaque(Minecraft.getInstance().gameRenderer.mainRenderTarget());
    }

    /**
     * Render into the exact target owned by the caller. Aetherium may temporarily replace or
     * wrap Minecraft's main target while a shader pack is active; using its target parameter
     * keeps Voxy's composite eligible for Aetherium's main-colour-to-G-buffer redirection.
     */
    public static void renderOpaque(RenderTarget target) {
        if (matrices == null || opaqueRendered || IrisUtil.irisShadowActive()) return;
        opaqueRendered = true;
        var gameRenderer = Minecraft.getInstance().gameRenderer;
        if (VoxyGraphicsBackend.usesBlaze3dRenderer()) {
            VoxyBlaze3DProbeRenderer.renderOpaque(matrices, target.getColorTextureView(),
                    target.getDepthTextureView(), camera, ((GameRendererStorage) gameRenderer).sodium$getFogParameters());
        } else if (VoxyGraphicsBackend.usesNativeVulkanRenderer()
                && MinecraftVkHost.get() instanceof MinecraftVkHostAdapter adapter) {
            var renderer = IVoxyRenderSystemHolder.getNullable();
            if (renderer != null && renderer.vkCore != null) {
                renderer.vkCore.renderFrame(target, adapter, matrices, camera.x, camera.y, camera.z);
            }
        }
    }

    public static void renderTranslucent() {
        renderTranslucent(Minecraft.getInstance().gameRenderer.mainRenderTarget());
    }

    /** Render translucent LODs into the same caller-owned target as the opaque pass. */
    public static void renderTranslucent(RenderTarget target) {
        try {
            if (matrices == null || !VoxyGraphicsBackend.usesBlaze3dRenderer() || IrisUtil.irisShadowActive()) return;
            var gameRenderer = Minecraft.getInstance().gameRenderer;
            var fog = ((GameRendererStorage) gameRenderer).sodium$getFogParameters();
            VoxyBlaze3DProbeRenderer.renderWater(matrices, target.getColorTextureView(), target.getDepthTextureView(), camera, fog);
        } finally {
            matrices = null;
            camera = null;
            opaqueRendered = false;
        }
    }

    private VoxyTerrainRendering() {}
}
//? endif
