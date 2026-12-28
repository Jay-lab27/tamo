# TAMO 0.9.0 — earned cosmetic shop

77 permanent pieces across 10 collections: Sport, Streetwear, Cyber, Champions,
Winter, Christmas, Adventure, Space, Halloween and Everyday heroes.

## What players can buy

- 20 full costumes: Santa, elf, snow parka, gingerbread, vampire, witch,
  skeleton, pumpkin, wizard, knight, ninja, samurai, astronaut, space pilot,
  pirate, detective, medic, firefighter, cyber runner and champion armor.
- 12 tops, 6 bottoms, 6 shoes, 15 headwear pieces, 7 face accessories,
  6 back pieces and 5 pixel auras.
- XML artwork: 122 new editable vector layers, including separate male/female
  garments. Shop pieces have unique motifs or silhouettes rather than merely
  changing a free colour. No generated bitmap artwork or image posters are used.

## Player flows

Shop supports search, category/collection/rarity/ownership filters, affordability,
price/level sorting and eight-item pagination. Item details offer current-look
comparison, male/female fit previews, explicit price and unlock requirements,
wishlist, saving goal, purchase confirmation and wardrobe access. A purchase
opens a dedicated unlock celebration. Collections show ownership progress.

Purchases use earned coins only. All pieces work for both characters. Christmas
and Halloween stay available year-round. There are no token purchases, loot
boxes, real-money transactions, item expirations or training-stat boosts.
The legacy Tokens route explains the coin-only economy rather than selling packs.

Wardrobe lists owned pieces and three free starter outfits. Individual equipped pieces can be removed without losing
ownership or resetting other slots. Up to ten complete
looks can be saved, equipped and deleted. Clearing shop layers keeps ownership.
Character identity, skin tone and hairstyle remain customizable for free.
Changing the free clothing replaces the paid clothing layer, without losing it.

## Progression

Session XP and base coins remain unchanged: workouts earn 5 XP per valid
completed set, capped at 50; activities earn 1 XP per minute, capped at 30.
Base session coins equal XP divided by five, rounded down. Level-ups grant 100.

An eligible save adds 20 bonus coins once per local calendar day. Eligibility:
a workout at least five minutes long with three completed valid working strength
sets, or an activity at least ten minutes long. Workouts and activities share
this daily bonus. There is no streak loss or reward for training on a rest day.

One-time lifetime training milestones award 50 / 100 / 250 / 500 / 1,000 coins
at 3 / 10 / 25 / 50 / 100 qualifying records. The same eligibility rules apply.
Bonus receipts persist independently of logs, so deleting/editing/recreating
records cannot reclaim the same daily or milestone receipt. Corrections do not
mint another reward. Records are user-entered local data, not anti-cheat verified.

Everyday items start at 60 coins. Rarer costume prices rise to 1,800 and the most
exclusive aura to 2,200. Level requirements range from 1 to 12; selected epic and
legendary pieces also require 10, 25 or 50 qualifying sessions. These prices are
initial tuning values, not a play-tested retention model.

## Persistence and safeguards

Coin deduction, ownership and purchase receipts update together in shared state.
Repeated purchase calls for an owned item cannot charge again. Purchase methods
check balance, level and training requirements; UI confirmation repeats the
exact cost and remaining balance. Purchases do not auto-grant currency.

Appearance keys append optional shop slots, preserving older saves. Wardrobe,
wishlist, saving goal, purchase and bonus receipts are stored in the existing
app-private local record file. Saved outfits and normal character edits strip
unowned paid slots. Debug try-on state is separate and never persisted.
Existing cosmetic names are preserved as ownership keys. Legacy cosmetic owners
keep their item, even where the new catalog price differs.

This is a local prototype economy without server-side receipts or tamper-proof
currency. Cloud backup, billing and iOS device verification remain unfinished.

## Verification

Android build and all 94 host tests pass, including 11 shop tests. Tests cover
catalog uniqueness, both fit variants, atomic coin deductions, repeated-purchase
protection, lock/balance failures, outfit mixing, unowned-slot stripping,
backward-compatible persistence, shared daily bonus limits, milestone receipts,
and integration through the actual activity-save reward path.

All 122 new XML layers have valid 80 × 112 viewports and in-bounds pixel paths.
All 38 gendered garment pairs have distinct male/female assets. The generator's
`--check` mode verifies that checked-in XML matches its editable source.

Native purchase verification passed on a dedicated TAMO_Shop emulator, using an
explicit test-only 2,000-coin / level-8 wallet fixture. Buying Santa's training
suit deducted exactly 360 coins. Ownership, equipment and saved outfit survived
restart. Re-equipping did not charge again. Wishlist/saving-goal controls and
locked-item progress navigation passed. The fixture was never put on the user's
emulator. Manifest: `tmp/prototype-review/shop-purchase-review.json`.


Native artwork checks passed for all 20 full costumes and 11 representative
clothing/accessory/back/aura pieces on both male and female characters: 62 fit
previews with no fatal app errors. Screenshots were visually inspected, including
contact sheets for all costumes and sampled accessories. Hat coverage was fixed
so covered hairstyles do not protrude above hats. Try-on previews remain still
for direct comparison; normal character idle behavior is preserved.
Manifest: `tmp/prototype-review/shop-artwork-review.json`; screenshots use
`cosmetic-review-<index>-male/female.png`.

The final native single-slot removal check also passed: unequipping the purchased
Santa costume kept ownership, re-equipping cost nothing, and the equipped look
survived reopening. Manifest: `tmp/prototype-review/shop-unequip-review.json`.

Final layout checks passed on 12 light-theme screens and 7 dark-theme shop
screens, with zero failed checks and zero fatal app errors. These include the
shop, item details, wardrobe, collections, wishlist, coin earning and unlock
states, plus light-theme Home, You, Character, Share and Level regression checks.
The final layouts and costume/accessory contact sheets were visually inspected.
Manifests: `results-shop-final.json` and `results-shop-final-dark.json`.

The final Android debug APK is 0.9.0 (code 11), installed on the existing
emulator. The dedicated shop-review emulator and its seeded wallet were removed
after verification. The catalog remains 112 exercises, 56 routines and 15 activity
types; the app now has 86 shared screen routes. iOS remains unverified on Windows.
