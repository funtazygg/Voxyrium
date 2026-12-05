package me.cortex.voxy.client.compat;

import net.fabricmc.loader.api.FabricLoader;

/** Optional integration with Aetherium's RenderPearl/G-buffer rendering path. */
public final class AetheriumCompat {
    private static final boolean INSTALLED = FabricLoader.getInstance().isModLoaded("aetherium");

    private AetheriumCompat() {
    }

    public static boolean isLoaded() {
        return INSTALLED;
    }
}
