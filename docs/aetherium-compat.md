# Aetherium compatibility (Minecraft 26.3)

Voxyrium detects Aetherium by its Fabric mod id (aetherium). When no renderer choice
has been saved in config/voxy-config.json, it selects Voxy's Blaze3D renderer so the
Voxy composite passes are submitted through RenderPearl. Aetherium can then redirect
those passes to its G-buffer.

The optional MixinAetheriumShaderPackEngine places Voxy's opaque composite before
Aetherium's opaque-depth capture and deferred programs, and Voxy's translucent composite
after the deferred stage. Aetherium owns the surrounding classic-transparency sequencing;
Voxy disables its competing pass split in this mode.

A saved explicit renderer choice is respected. The Native Vulkan renderer records directly
into Minecraft's Vulkan command buffer and does not pass its composite through RenderPearl,
so it cannot be redirected by Aetherium's G-buffer hooks. Blaze3D is therefore the
recommended renderer when Aetherium shader packs are active.

## Current limitations

This bridge is a G-buffer-aware composite path, not full parity with Voxy's Distant Horizons
shader integration. Voxy still shades its LODs with its own renderer before compositing;
it does not yet expose per-face Voxy material/normal data as Aetherium shader-pack terrain
program inputs, nor does it submit Voxy LOD casters into Aetherium's shadow-map pipeline.
Shader packs can process the resulting colour/depth composite, but pack-specific terrain
lighting, material effects, and LOD shadows are not guaranteed.

Runtime visual testing with a loaded shader pack is still required; a successful Gradle
build validates the source and mixin configuration, not visual correctness.
