# Antigravity prompt — TAMO personal coach and customizable Flex

Act as a senior mobile product designer and Kotlin/Compose Multiplatform engineer.
Implement the changes below in the existing TAMO app. Deliver working behavior,
reviewable code, verification evidence and an accurate Markdown handoff.
Do not stop at a proposal, generated image, mockup or static screens.

## Product identity

TAMO is a personal fitness coach and companion for gym, home and calisthenics.
It should help a beginner answer:

1. What should I do today, and why?
2. How do I perform it and record it?
3. How did I do, and what should I do next?

Flex is TAMO's customizable achievement and fitness-story editor. People should
be able to turn real effort into something they want to share, using their own
photo, visual style and optional pixel character.

Make Flex's value concrete through useful customization, reusable styles and
truthful progress storytelling. Do not simply claim it is better than other
apps. Build a distinctive experience that users can actually demonstrate.

Keep the first experience simple and reveal additional controls when requested.
Experienced users must retain access to the existing tools. Feature count is
not an acceptance criterion.

## Inspect the existing work first

Workspace:

D:\Development\BIT DevWork\Mobile App\IOS and Android Compatibility\Tamo

Read applicable AGENTS.md files, README.md and:

- docs/beginner-experience.md
- docs/photo-stories.md
- docs/prototype.md
- docs/screen-inventory.md
- docs/tracking-foundation.md
- docs/character-assets.md
- docs/darkforge.md

At writing, androidApp/build.gradle.kts declares 0.12.0 / code 14.
The beginner-experience document reports guided setup, guided main screens,
one-exercise-at-a-time logging, simplified sharing disclosures and 112 passing
host tests. It still describes native review as pending.
Verify current code and results; documentation is not fresh test evidence.
Other work may have changed the workspace since this prompt was written.

Locate BeginnerExperience.kt, PrototypeState.kt, MainPages.kt, TrainingPages.kt,
ShareCards.kt, ShareData.kt, platform ShareMedia implementations and
TrainingStorage.kt. Build on the guided experience and real Android export
already present. Do not recreate working flows or replace them with simulations.
Respect user changes and coordinate through the Markdown notes if another agent
is editing the same files.

## Mandatory Markdown records — every session

The user explicitly requires Markdown files so Codex can review your progress
and continue later. Chat replies alone are not sufficient.

Create or maintain:

1. docs/antigravity/PLAN.md — scope, priorities, stable task IDs and acceptance checks.
2. docs/antigravity/PROGRESS.md — current activity, changed files and verification.
3. docs/antigravity/HANDOFF.md — the exact state needed to resume.

Before coding, read existing notes and update PLAN.md and PROGRESS.md.
Update PROGRESS.md after each meaningful implementation or verification step,
before changing direction, and before ending a session.
Update HANDOFF.md before pausing, handing off or declaring completion.
Use timestamps with timezone, a concise current summary and an append-only
activity history.

Use these statuses consistently:

- Not started
- In progress
- Implemented, not verified
- Verified
- Blocked

Each progress entry must identify:

- Task ID and intended user-visible result.
- What you are working on now and the files involved.
- What actually changed and why.
- Checks actually run, results, and evidence paths.
- Failures, limitations, remaining work and the next concrete action.

Never mark a feature Verified because a screen exists or the build compiles.
Distinguish implementation, host tests, native interactions and visual review.
Retain failed-check context and explain the resolution.

HANDOFF.md must include:

- Current version and last verified build/artifact.
- Completed tasks, active task and unfinished acceptance checks.
- Changed files and each file's purpose.
- Commands to build, test and resume.
- Blockers and relevant logs/screenshots.
- Migrations, platform limitations and the next specific action.

End each chat response with the Markdown paths you updated. Do not assume
Codex can see your private chat or automatically monitor your work.

## Priority 1 — personal coaching that drives real actions

### Before training

- Preserve the short setup already implemented. Request only information needed
  for the next recommendation; allow optional profile details and customization later.
- Respect goals, experience, time budget, location, equipment and actual history.
  Reuse the existing Philippine budget-gym equipment presets where appropriate.
- Home should offer one obvious next action: a recommended session, resume an
  unfinished session, or an appropriate rest/recovery state.
- Explain the recommendation briefly, including equipment, estimated time and
  what happens when Start is tapped.
- Offer small, explicit alternatives: less time, different equipment or an
  easier variation. Beginners should not need to search the entire catalog first.
- Check actual routine difficulty, equipment and duration estimates. Do not
  relabel a long or advanced routine as a short beginner session.

### During training

- Reuse the guided logger and exercise demonstrations.
- Make the current exercise, next action, completed sets and rest state clear.
- Explain unfamiliar terms inline or through optional help.
- Support unavailable-equipment substitutions, easier variations, skipping an
  exercise and finishing a partial session without losing valid completed work.
- Use appropriate load/repetition/hold fields.
- Reuse valid previous working-set loads when available; do not invent starting weights.
- Do not imply that an animation, timer or scripted message evaluates live form.

### After training and next time

- Summarize actual completed work and provide an understandable next step.
- Allow an optional simple effort check-in: too easy, about right or too hard.
- Use valid past sessions and feedback to propose conservative next-session
  adjustments where supported. Explain the reason and let the user review/change
  the recommendation. Never silently rewrite completed history.
- Handle missed and partial sessions without shame or demands to catch up.
- Respect rest days and the user's schedule. Cosmetic progression must not
  encourage excessive exercise or penalize rest.
- Reported pain must not trigger an invented diagnosis or rehabilitation plan.
  Provide an appropriate stop/modify/escalate interaction.

The coach must work meaningfully with local data. A decorative chat bubble,
motivational quote or static plan is not sufficient. Document recommendation
rules, inputs, fallbacks and limits. Do not pretend deterministic recommendations
are a live AI consultation, or introduce a paid service, compulsory account or
cloud data transfer simply to add an AI label.

## Priority 2 — Flex that is distinctive and worth using

### Easy by default

Keep the main journey short:

Completed session → optional Flex → add photo → choose style → save/share.

- Keep the selected session bound to its actual record.
- Show a polished useful result before opening detailed controls.
- Refine a few genuinely different starting compositions:
  photo with bold stacked stats; compact stats with an imported route;
  and a progress/character composition.
- Preserve the person's photo as the main subject by default.
- Keep advanced customization inside Customize/More options.
- Sharing stays optional; completing training never requires posting it.

### Meaningful customization

Audit and improve the current implementation where needed:

- Original photo colors, orientation, crop, zoom and repositioning.
- Metric selection, ordering, sizing, alignment and positioning.
- A coherent choice of properly licensed typefaces and colors.
- Contrast controls, readable text, safe margins and useful alignment/snapping
  guidance when moving elements.
- Optional character/earned outfit, branding, caption and earned XP.
- Story, Square and Portrait layouts that survive ratio changes.
- Transparent statistics/route overlays where supported.
- Useful reset/undo behavior.
- Named reusable styles: save a design, apply it to another completed session,
  and edit/delete it.

Persist style settings accurately. Never accidentally reuse the old session's
numbers, caption or raw route data when applying a style to a different session.
Do not expose all editor controls at once. The basic path must not require
understanding GPX, font sizes or positioning sliders.

### TAMO-specific value

Connect coaching, progress and the companion through the same completed activity:

- Offer a relevant progress story when a real milestone is earned.
- Where records support it, show a truthful comparison with comparable prior
  work. Define comparison rules and handle missing or incomparable data.
- Let the user express the achievement through a reusable style and optional
  customized character.
- Make suggested captions editable. Do not invent improvements, calorie burn
  or training effectiveness.

Make the distinction visible in working interactions, not marketing claims.
Do not add a public feed, follower system or competitive leaderboard to achieve this.

### Truth, privacy and export

- Preserve correct distance, pace, speed, duration, load, repetitions and hold
  metrics, including kilometre/mile and swimming/rowing pace conventions.
- Never fabricate records, GPS, heart rate, calories or elevation.
- Keep GPX import labeled as import; live GPS is not currently implemented.
- Preserve segment gaps, route trimming and privacy controls.
- Missing metrics stay absent. A deleted record must not resolve to another activity.
- Inspect actual exported PNGs: transparency, ratio, photo crop, text placement
  and element visibility must match the design.
- Preserve real Android photo selection, gallery saving and native sharing.
- Any new draft persistence must be explicit, local and privacy-conscious.
  Do not silently upload photos or save raw routes inside style presets.
- Do not introduce paid restrictions or remove existing free sharing controls.

## Priority 3 — one coherent beginner experience

- Preserve the current quiet surfaces, typography, spacing and restrained red accents.
- Give the coach's next action a clear hierarchy over secondary tools.
- Keep the existing five tabs unless an evidenced navigation problem requires a change.
- Preserve guided and full/experienced access. Reduce initial decisions without
  deleting useful existing capabilities.
- Keep editable front-facing XML pixel characters and distinct male/female
  clothing/armor. Do not replace them with generated bitmap artwork.
- Preserve ownership, free starters, saved outfits, XP/coin rules, workouts,
  routines and activity history.
- Keep detailed analytics, equipment management and shop access in suitable
  secondary entries instead of competing with the first workout.
- Keep unavailable prototype integrations out of the normal beginner path.
- Cover empty history, partial sessions, offline use, denied/cancelled selection,
  invalid files, export errors, large text and reduced motion.

Previous informal ease-of-use scores are design opinions, not measured research.
Use concrete usability criteria and distinguish your walkthrough from real-user testing.

## Execution and verification

1. Audit current code and notes. Identify existing functionality, unfinished work
   and the highest-impact gaps. Write the plan, then continue implementation;
   do not wait for approval of routine reversible choices.
2. Work on coaching first, then Flex and polish. Make coherent reviewable changes
   and maintain the Markdown records throughout.
3. Add meaningful tests for recommendation eligibility/fallbacks, completion,
   adaptation rules, migrations, style persistence, metrics and privacy.
   Do not add tests that merely repeat static UI labels.
4. Run the relevant existing checks and build. Typical commands:

   - .\gradlew.bat :shared:testAndroidHostTest
   - .\gradlew.bat :androidApp:assembleDebug

   Verify the local JDK/SDK setup rather than replacing unrelated settings.
5. Check native interactions, light/dark layouts and actual exported cards.
   A passing build is not a usability test.
6. Use an isolated device/emulator and clearly marked fixtures. Do not seed fake
   records into user data, alter balances, wipe data, or take over a device used
   by the user/another task. Do not kill unrelated apps, builds or processes.
7. Verify legacy profiles, history and purchases survive updates. Keep platform
   limitations explicit: iOS media/reminder integrations and iOS builds are not
   currently verified on Windows. Do not claim parity without implementation
   and evidence.
8. Update relevant product docs and handoff notes with actual outcomes,
   remaining limitations, version and artifact paths. Never invent test counts,
   screenshots, usability-study results or release-readiness claims.

## Acceptance checklist

- [ ] A new user reaches an equipment-appropriate guided session without an
      account, body measurements or full character/shop setup.
- [ ] Home gives a clear next action and a concise recommendation reason.
- [ ] Beginners can get guidance, log, rest, substitute, skip and finish without
      losing valid work.
- [ ] Eligible training rewards are awarded once. Reviewing/adapting a plan
      neither creates rewards nor corrupts completed records.
- [ ] A post-session check-in produces an explainable, reviewable next
      recommendation or a documented safe fallback.
- [ ] Rest, missed sessions, missing equipment and missing history are handled.
- [ ] Flex's photo/style/save path works with advanced options closed.
- [ ] A saved style applies to a different session with that session's correct
      metrics, survives reopening, and can be edited/deleted.
- [ ] Core photo, grid/route and progress/character compositions have inspected
      exported examples in supported ratios.
- [ ] Framing, text, visibility and privacy export correctly without unwanted
      overlaps, clipping or editor controls.
- [ ] Empty/deleted records, invalid GPX, cancelled selection and export errors
      have useful recovery states.
- [ ] Existing history, routines, cosmetic ownership and free features survive.
- [ ] Implementation, host tests, native checks and visual review are reported separately.
- [ ] PLAN.md, PROGRESS.md and HANDOFF.md accurately describe the delivered state.

Leave incomplete checks open, record the concrete reason and next step, and
finish independent work that remains possible.

## First and final responses

First: identify the current implementation you inspected, state the first
concrete change and list the Markdown files created/updated. Then proceed.

Final: describe user-visible changes, actual verification, important limitations
and the build/artifact location. Always include the paths/links to PROGRESS.md
and HANDOFF.md so Codex can review and continue.
