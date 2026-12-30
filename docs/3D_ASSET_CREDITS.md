# 3D asset credits

## Round Glasses
- Asset: Round Glasses, GLB (approximately 1.0 MB), 9,196 triangles.
- Source page: https://grab3d.com/models/props/glasses/
- Direct GLB: https://grab3d.com/dl/glasses/glasses.glb
- License: CC0 1.0 / public domain dedication, as stated on the source page.
- Materials: 2K textures (base color, roughness, metallic and normal).
- Integration: SceneView (Filament) with touch orbit, pan and zoom in the Android companion UI.

The Android CI workflow downloads the model into app/src/main/assets/models/glasses.glb before assembling the APK. The binary is not committed to Git; the built APK contains it and can display it offline.
