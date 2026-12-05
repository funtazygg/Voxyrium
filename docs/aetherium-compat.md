# Aetherium compatibility (Minecraft 26.3)

Voxyrium detects Aetherium by its Fabric mod id (`aetherium`). When no renderer choice
has been saved in `config/voxy-config.json`, it selects Voxy's Blaze3D renderer so the
Voxy composite passes are submitted through RenderPearl. Aetherium can then redirect
those passes to its G-buffer.

The optional `MixinAetheriumShaderPackEngine` submits Voxy's opaque composite before
Aetherium captures opaque depth and runs deferred programs, and submits Voxy's
translucent composite after the deferred stage. The bridge is used only while Aetherium reports an active shader-pack world frame. If its pack is disabled, Voxy falls back to its ordinary Sodium terrain-pass integration instead of waiting for an Aetherium hook that will not run. Both shader-pack passes use the exact
`RenderTarget` supplied to Aetherium's `afterOpaque` hook. This is important: Aetherium
redirects a pass only when its colour attachment is the same main target that the
shader-pack engine is managing. Looking up `Minecraft.gameRenderer.mainRenderTarget()`
again can select a different target during wrapped/scaled rendering and silently bypass
the G-buffer redirect.

For runtime diagnosis, Voxyrium logs each diagnostic once per client session (not every frame) when the Aetherium hook is reached:

- `Aetherium Voxy G-buffer redirect: ... redirected=true` means RenderPearl replaced
  the destination with Aetherium's G-buffer attachments. `redirected=false` means the
  pass missed that routing and is still targeting the original framebuffer.
- `Aetherium Voxy pipeline substitute: voxy:...composite, substituted=true` means
  Aetherium recognised Voxy's compiled pipeline and replaced it with a widened pipeline
  that can render into the pack's G-buffer. `substituted=false` means the compiled Voxy
  pipeline was not replaced.

A saved explicit renderer choice is respected. The Native Vulkan renderer records
directly into Minecraft's Vulkan command buffer and does not pass its composite through
RenderPearl, so it cannot be redirected by Aetherium's G-buffer hooks. Blaze3D is
therefore the recommended renderer when Aetherium shader packs are active.

## Current limitations

This bridge is a G-buffer-aware composite path, not full parity with Voxy's Distant
Horizons shader integration. Voxy still shades its LODs with its own renderer before
compositing; it does not yet expose per-face Voxy material/normal data as Aetherium
shader-pack terrain program inputs, nor does it submit Voxy LOD casters into Aetherium's
shadow-map pipeline. Shader packs can process the resulting colour/depth composite, but
pack-specific terrain lighting, material effects, and LOD shadows are not guaranteed.

A successful Gradle build validates source compilation and static pipeline checks, not
visual correctness. Runtime testing with a loaded shader pack is still required. When
reporting a rendering issue, include both `Aetherium Voxy G-buffer redirect` lines and
the corresponding `Aetherium Voxy pipeline substitute` lines from the log.
