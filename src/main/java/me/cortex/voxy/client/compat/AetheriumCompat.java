package me.cortex.voxy.client.compat;

import me.cortex.voxy.common.Logger;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;

/** Optional integration with Aetherium's RenderPearl/G-buffer rendering path. */
public final class AetheriumCompat {
    private static final boolean INSTALLED = FabricLoader.getInstance().isModLoaded("aetherium");
    private static final String ENGINE_CLASS = "dev.spacebod.aetherium.shaders.engine.ShaderPackEngine";
    private static final Method ENGINE_GET = findEngineMethod("get");
    private static final Method ENGINE_WORLD_ACTIVE = findEngineMethod("worldActive");
    private static volatile Object engineInstance;
    private static volatile boolean reflectionFailureLogged;

    private AetheriumCompat() {
    }

    public static boolean isLoaded() {
        return INSTALLED;
    }

    /**
     * True only while Aetherium is actually drawing a shader-pack world frame.
     * Merely having the mod installed is not enough: without an active pack its
     * afterOpaque hook is not reached, so Voxy must use its normal terrain-pass path.
     */
    public static boolean isShaderPackActive() {
        if (!INSTALLED || ENGINE_GET == null || ENGINE_WORLD_ACTIVE == null) {
            return false;
        }
        try {
            Object engine = engineInstance;
            if (engine == null) {
                synchronized (AetheriumCompat.class) {
                    engine = engineInstance;
                    if (engine == null) {
                        engine = ENGINE_GET.invoke(null);
                        engineInstance = engine;
                    }
                }
            }
            return Boolean.TRUE.equals(ENGINE_WORLD_ACTIVE.invoke(engine));
        } catch (ReflectiveOperationException | RuntimeException exception) {
            if (!reflectionFailureLogged) {
                reflectionFailureLogged = true;
                Logger.warn("Unable to query Aetherium shader-pack state; falling back to Voxy's normal terrain path", exception);
            }
            return false;
        }
    }

    private static Method findEngineMethod(String name) {
        if (!INSTALLED) {
            return null;
        }
        try {
            Class<?> engineClass = Class.forName(ENGINE_CLASS, false, AetheriumCompat.class.getClassLoader());
            return engineClass.getMethod(name);
        } catch (ReflectiveOperationException | LinkageError exception) {
            Logger.warn("Aetherium compatibility could not resolve ShaderPackEngine." + name + "()", exception);
            return null;
        }
    }
}
