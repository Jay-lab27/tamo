# TAMO 0.10.0 — Darkforge armor and shop polish

The shop now contains **91 cosmetics**, including **26 full costumes**, across
**11 collections**. The six new armor sets are original dark-fantasy designs with
weathered metal, layered cloth, heavy pauldrons, closed helms and worn cloaks.
No game logos, named character outfits, screenshots or third-party game assets
were imported. The runtime artwork remains editable XML pixel geometry.

The male and female body layers use different armor construction: broad twin
breastplates and heavy pauldrons for male characters; a pointed single cuirass,
swept shoulder guards and split hip panels for female characters. Both remain
fully armored. All six pairs differ by 615–775 authored pixels, rather than a
one-pixel waist adjustment. Helmets and collection palettes remain coordinated.

Legs have been rebuilt with continuous thigh, knee and shin coverage, restrained
highlights, attached boots and level dark soles. Shorter tassets and split cape
hems keep the two legs readable. Generator checks reject disconnected legs,
joined feet or uneven soles for every set and fit.

## Collection

| Armor | Coins | Level | Qualifying sessions | Rarity |
|---|---:|---:|---:|---|
| Ashen Warden | 600 | 3 | 0 | Rare |
| Briar Exile | 800 | 4 | 0 | Epic |
| Cathedral Sentinel | 1,050 | 6 | 10 | Epic |
| Duskbound Ronin | 1,200 | 7 | 10 | Epic |
| Frostgrave Knight | 1,500 | 8 | 25 | Legendary |
| Dawnrelic Sovereign | 2,000 | 10 | 25 | Legendary |

Each suit includes its matching helm and cloak. Separate pieces add a rusted
greathelm, pilgrim hood, broken circlet, three mixable cloaks, ash particles and
a pale wisp ring. Buying a complete set does not require buying its built-in
helm or mantle separately. Standalone accessories have different artwork.

## Polish and interaction

- Compact shop header with a wallet/ownership line, a Darkforge feature panel,
  and visible collection, wishlist and earning shortcuts.
- Featured sorting puts the new armor collection first. Existing seasonal
  collections remain available through the collection browser and filters.
- Cards use restrained rarity borders/labels and show price separately from
  unlock requirements. Existing ownership and saving goals are preserved.
- Prices and level requirements appear near the top of item details. The Darkforge feature banner is hidden inside its own collection to avoid duplicate navigation.
- Darkforge details use a charcoal gradient stage, material-coloured rarity
  accents, individual descriptions and explicit helm/mantle inclusion.
- Try-on supports Helm on / Face visible. An owned, equipped suit updates the
  choice immediately. Buy & equip applies the selected preview state.
- Wardrobe has a saved Show armor helmet toggle. Custom headwear takes priority
  over a set's matching helm. Full helmets hide covered face, ears and front hair; padded gorgets close the neck gap. Long rear
  hair can remain below the helmet. A separate back piece replaces the built-in
  mantle for mixing rather than stacking two armor cloaks.
- Appearance serialization appends one optional helmet-visibility field. Older
  saved looks default to showing matching helms, preserving previous behavior.

No earning prices or existing rewards were changed. All purchases remain
cosmetic-only, use earned coins, work for both characters, and persist locally.
Free starter clothing stays available.

## Assets and verification

`tools/darkforge_assets.py` adds 32 XML layers through the existing
`tools/build_cosmetic_assets.py` generator: 12 male/female armor bodies,
6 matching helms, 6 set cloaks, 3 standalone headwear pieces, 3 mixable cloaks,
and 2 effects. Total shop artwork: 154 XML layers. All paths were checked against
the shared 80 × 112 viewport, and each armor has distinct male/female fit assets.

Android assembly and all 98 host tests pass. Four new tests cover the collection,
helmet visibility for both types and legacy keys, owned open-helm restoration,
and enforcement of endgame level/training requirements without duplicate charges.

Native Android checks passed for all six sets in male/female fits with helmets
on/off (24 previews), plus the eight separate pieces. The resulting screenshots
were inspected, including a side-by-side sheet of all twelve closed-helmet fits.
Manifest: `tmp/prototype-review/darkforge-artwork-review.json`; comparison:
`tmp/prototype-review/darkforge-armor-fits.png`.

An isolated emulator purchase test bought Ashen Warden through the normal
collection flow with a disposable 2,000-coin fixture. It applied the chosen open
helmet, deducted exactly 600 coins, restored ownership and the 1,400 balance,
persisted the wardrobe helmet toggle across reopening, and restored a saved
open-helmet outfit. Manifest: `tmp/prototype-review/darkforge-purchase-review.json`.
The fixture was never applied to the user's existing emulator.

Both pages of the 14-piece Darkforge collection were checked through normal
pagination, including opening the last item. The shared layout sweep passed
12 light-theme screens and 7 dark-theme shop screens, with no failed checks
or fatal app errors. Manifests: `darkforge-collection-review.json`,
`results-darkforge-final.json` and `results-darkforge-final-dark.json` under
`tmp/prototype-review`. Shop, wardrobe and all twelve armor fits were visually
inspected. A cramped collection shortcut label was shortened to Browse.

The delivered APK was rebuilt after that label fix. Shop was checked again in
both themes, along with a female Dawnrelic detail preview in dark mode. These
checks passed and were visually inspected. Final manifest:
`tmp/prototype-review/darkforge-delivery-review.json`.

Android 0.10.0 (code 12) is installed on the existing emulator without launching
or altering its saved wallet. The isolated Darkforge emulator and its temporary
AVD/wallet were removed after verification; screenshots and QA manifests remain.

The iOS code path remains unverified on Windows. This is a local prototype
cosmetic economy, without server-validated wallets or cloud purchase receipts.
