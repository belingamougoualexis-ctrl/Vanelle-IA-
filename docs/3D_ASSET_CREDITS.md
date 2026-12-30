# 3D asset credits

## Black Frame Eyeglasses
- Asset: Black Frame Eyeglasses, realistic thick matte-black rectangular acetate frame, clear lenses, metal hinge rivets and nose pads.
- Source page: https://mint.gg/free-3d-models/black-frame-eyeglasses
- Direct GLB: https://cdn.mint.gg/owned-artifacts/1b7ce2930746e1a11ed0a4890aed4b4472ba12eda2cd1f87c5eb70cfd7cda792
- Format: GLB with embedded textures/materials, approximately 1.2 MB and 19,554 triangles.
- License: CC0 1.0 Universal, as stated by the model publisher.
- Integration: SceneView (Filament) with touch orbit, pan and zoom in the Android companion UI.
- Presentation: enlarged 3D hero viewport with physically based model materials; actual output resolution follows the Android display and GPU.

The Android CI workflow downloads the model into `app/src/main/assets/models/glasses.glb` before assembling the APK. The binary is not committed to Git; the built APK contains it and can display it offline.
