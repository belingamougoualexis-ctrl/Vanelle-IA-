# 3D asset credits

## Black Frame Eyeglasses
- Asset: Black Frame Eyeglasses, realistic thick matte-black rectangular acetate frame, clear lenses, metal hinge rivets and nose pads.
- Source page: https://mint.gg/free-3d-models/black-frame-eyeglasses
- Direct GLB: https://cdn.mint.gg/owned-artifacts/1b7ce2930746e1a11ed0a4890aed4b4472ba12eda2cd1f87c5eb70cfd7cda792
- Format: GLB with embedded textures/materials, 1,238,456 bytes and 19,554 triangles (publisher-published file facts).
- License: CC0 1.0 Universal, as stated by the model publisher.
- Integration: SceneView (Filament) with touch orbit, pan and zoom in the Android companion UI.
- Presentation: 360 dp interactive 3D hero viewport, model fitted to a balanced 0.82 m scene scale, rendered in real time by Filament. Output pixel resolution and anti-aliasing are determined by the Android display, GPU and renderer; this is not a forced 4K output. The published model specifies three embedded textures but does not publish a 4K texture-resolution guarantee.

The Android CI workflow downloads the model into `app/src/main/assets/models/glasses.glb` before assembling the APK. The binary is not committed to Git; the built APK contains it and can display it offline.
