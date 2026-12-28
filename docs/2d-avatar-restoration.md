# Restored 2D avatars; retained 3D exercises

The personal character uses the original layered pixel artwork again in character
editing, clothing and hair choices, profile, wardrobe, shop previews and other
avatar displays. Original skin, hair, eye and clothing palettes/defaults are
restored. Existing saved choice keys, ownership, progression and outfits remain
compatible; there is no save-data reset or migration.

Idle breathing, walk/run previews, finite selection/equip acknowledgements and
celebrations remain animated. Cached flat source pixels follow the existing
ten-part rig in a 2D Canvas batch, retaining original colors. Sprite preparation
and frame transforms run off the UI thread. Hidden/background views stop their
animation clock; reduced motion produces a static pose. Clothes, hair, hats,
facewear and back items retain their existing layer order and attachment masks.
The editor keeps Idle/Walk/Run buttons; its 3D orbit hint is removed.

The 3D exercise system is unchanged. SHA256 checks confirm all 13 recorded model,
animation, framing and platform viewport files match their pre-restoration versions.
Standing, floor, warm-up and cooldown demonstrations continue using that renderer.

Validation: 35 targeted tests passed with zero failures/errors, including flat
sprite motion, both types, equipped cosmetics, reduced motion, saved appearance,
onboarding, shop state and exercise-character selection. Android debug assembly
and release Kotlin compilation passed. The original 44 XML exports also pass the
asset consistency check. iOS execution was not available on this Windows host.

Actual emulator results and screenshots:

Both male and female editors passed visual checks, Run changed actual sprite
pixels, and ten outfit changes completed without creating a native 3D character
worker. Profile, wardrobe and shop-item previews also used 2D. Switching male and
female exercise demos still initialized the native 3D exercise viewport. The
updated APK was installed on the test emulator and the app left backgrounded.

- [Runtime checks](../output/2d-character-restore/runtime.json)
- [Male 2D editor](../output/2d-character-restore/2d-male-outfit.png)
- [Female 2D editor](../output/2d-character-restore/2d-female-outfit.png)
- [2D run preview](../output/2d-character-restore/2d-running.png)
- [3D exercise, male](../output/2d-character-restore/3d-exercise-male.png)
- [3D exercise, female](../output/2d-character-restore/3d-exercise-female.png)
- [Updated debug APK](../output/TAMO-2d-avatar-3d-exercises-debug.apk)

Main changes: `CharacterAppearance.kt`, `CharacterPreview.kt`, `CharacterScene.kt`,
`PixelCharacterCanvas.kt`, `CharacterEditor.kt` and companion aura presentation.
The prior industrial/faceted reports describe historical APKs with a 3D personal
avatar; this restoration supersedes that part of their integration.
