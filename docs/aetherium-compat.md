# Aetherium compatibility (Minecraft 26.3)

Voxyrium detects Aetherium by its Fabric mod id (`aetherium`). When no renderer choice
has been saved in `config/voxy-config.json`, it selects Voxy's Blaze3D renderer so the
Voxy render passes use RenderPearl.

## Rendering with a shader pack

Aetherium's shader-pack terrain path is a deferred G-buffer pipeline. Distant Horizons
is supported by Aetherium through dedicated `dh_terrain` / `dh_water` shader-pack
programs and a native LOD render pass. Voxy's current Blaze3D backend does not submit
that native LOD pass: it renders a pre-lit colour/depth image offscreen and composites
that image. Redirecting this fullscreen composite into Aetherium's G-buffer leaves the
shader pack without the normal, material and lighting inputs it expects for terrain.

Until Voxy exposes those per-face surface inputs through an Aetherium LOD pipeline, the
compatibility bridge uses a visibility-first fallback:

- When an Aetherium shader-pack world frame is active, Voxy's own terrain-pass hook is
  skipped so the composite is not submitted twice.
- The bridge captures that state at `ShaderPackEngine.afterHand` HEAD, before Aetherium
  clears its active-world flag.
- At `afterHand` RETURN, after Aetherium's deferred, composite and final stages have
  finished, Voxy submits its opaque and translucent composites directly to the supplied
  Minecraft main render target. The composite continues to depth-test against the vanilla
  world, so nearby vanilla geometry remains in front of distant LODs.
- When no Aetherium shader pack is active, Voxy uses its normal Sodium/Blaze3D terrain
  integration instead.

This fallback should make Voxy geometry visible with shader packs, but it does **not**
provide shader-pack deferred lighting, PBR material interpretation, shader-pack shadows,
or LOD shadow casters for Voxy geometry. Those require a true Aetherium LOD pipeline and
are not claimed by this compatibility layer.

The runtime log line
`Aetherium Voxy composite: submitted after shader-pack final pass`
confirms that the post-composite hook was reached. `Blaze3D probe frame` lines report
whether Voxy has drawable LOD meshes and submits draw calls.

## Renderer selection

A saved explicit renderer choice is respected. The Native Vulkan renderer records
directly into Minecraft's Vulkan command buffer and does not use this Blaze3D
post-composite path. Blaze3D is therefore the recommended renderer while an Aetherium
shader pack is active.

A successful Gradle build validates source compilation and static pipeline checks, not
visual correctness. Runtime rendering must still be checked in game.
