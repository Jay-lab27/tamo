# TAMO character assets

The personal avatar uses the original layered 2D artwork, including animated
idle, walk/run and celebration poses. See [2D avatar restoration](2d-avatar-restoration.md).
The XML layers below remain the editable source; 3D rendering is used for exercise
demonstrations independently of the personal avatar.

The character uses editable XML vectors built for TAMO (`jwyetdev`) in `tools/build_character_assets.py` (restoring the original character base layers, `jwyetdev`'s author-created custom base hair layers, procedural haircuts, and clothing layers). No external third-party sprite pack is included; confirm/document commercial ownership of the restored non-hair base look before commercial sale.

## Files

- `shared/src/commonMain/composeResources/drawable/tamo_character.xml` is the complete
  default character, ready to use as a single vector drawable. Named paths identify
  the body, eyes, hair, clothing and shoes for editing.
- `character_*.xml` in the same directory are the interchangeable layers used by
  `CharacterPreview` for live customization.
- `CharacterAppearance.kt` defines the supported choices and palettes.

All vectors share an 80 x 112 viewport with whole-number, axis-aligned coordinates.
`CharacterPreview` scales that grid in whole physical pixels to keep edges crisp
on Android and iOS. Keep every new layer aligned to this viewport.

## Use in shared Compose code

```kotlin
CharacterPreview(
    appearance = CharacterAppearance(
        hair = HairStyle.Swept,
        top = TopStyle.Sweatshirt,
        topColor = OutfitColor.Red,
        bottom = BottomStyle.Joggers,
    ),
    pixelsPerUnit = 8,
)
```

For the single static character, load `Res.drawable.tamo_character` with Compose
Multiplatform's `painterResource`. Avoid tinting the entire static character; it
already contains its final palette. The individual monochrome clothing and body
layers are deliberately tintable; detail layers preserve their own colors.

There are distinct male and female base bodies, with corresponding clothing fits.
The male hairstyle selection contains textured crop, side sweep and comma hair.
Comma hair retains the saved `Fade` key for compatibility with existing choices.
The female selection contains soft bob, long layers, side ponytail and sleek bun.
Each clothing style has a separate fit: crew tee/fitted tee, track jacket/zip jacket,
pullover/fitted hoodie, training/racer tank, training/running shorts, joggers/leggings.
Both characters start with a chalk tee, graphite bottoms and matching trainers.
The type choice is
independent of real body measurements. Use `CharacterAppearance.starter(type)` to
select a starter preset. Randomize preserves the type and uses its available hairstyles.
Type changes and restoration repair incompatible legacy hairstyles while retaining
the selected colors, clothes and accessories.

Layer order: back hair, body, face, eye whites, eye color, eye highlights, bottom, top, top details,
shoes, shoe details, front hair, accessory. No layer uses Android resource references, so the same resources can be
loaded by the shared Compose UI on both platforms.

## Preview scope

The starter screen opens a complete character setup flow: Body, Hair & eyes,
Outfit, Review, Ready. The live preview stays visible while the controls scroll.
It supports male/female choices, five skin tones, seven hairstyles across the two selections, five hair
colors, four eye colors, four tops, two bottoms, six clothing/shoe colors,
glasses, a sport headband,
randomize, reset confirmation and light/dark mode. Review shows the selected
appearance and saves a separate confirmed character for the preview session.
Editing the confirmed character restores those choices. State uses stable choice
names and survives supported activity recreation; there is no profile database or
permanent wardrobe storage yet.

The Outfit step includes three free starter presets: Default, Train and Warm-up.
All presets, individual clothes, colors and accessories are available immediately.
Selecting a preset changes clothing only; appearance remains intact. There are no
prices, locked items, currency deductions or purchases in this character setup.

The standalone `tamo_character_male.xml` and `tamo_character_female.xml` contain
the complete starter designs. `tamo_character.xml` is the male starter alias.
All base layers, restored original body/clothing layers, custom author-created base hairstyles, procedural hairstyles, and accessories are built cleanly in `python tools/build_character_assets.py` (run with `--check` to verify exports) and packed into `character.atlas` with `python tools/build_character_atlas.py`.

The artwork is front-facing vector art on the 80 x 112 grid. `CharacterScene` animates flat source pixels for breathing, walk/run and celebrations while preserving this 2D appearance.

Resource format reference:
https://kotlinlang.org/docs/multiplatform/compose-multiplatform-resources-usage.html
