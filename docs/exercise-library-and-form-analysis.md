# Exercise library and form analysis

## Catalog

The catalog grew from 156 to 453 entries by adding 26 fully authored exercises, 21 common cardio/yoga/Pilates exercises and 250 named range and tempo variations across 50 existing movements. The 250 variations include paused reps, slow eccentrics, 1.5 reps, lengthened partials and shortened partials. Existing names and animation IDs remain in place. The [catalog checklist](exercise-catalog-checklist.tsv) lists each entry, its targets, movement, required equipment, eligibility, difficulty, animation type and sampled mechanical measurements. Regenerate the mechanical data with `CatalogChecklistTest.exportChecklist`. The checked-in sheet also includes manual review notes.

The checklist samples 721 positions per animation, including side changes. The maximum observed step is approximately 0.026 m at that sampling interval. Bone lengths are checked separately. These measurements describe the procedural skeleton and cannot establish clinical correctness. Depth-tested sample sheets were inspected for each entry. This review covers sampled frames and angles, and does not certify technique. The variation column records possible additions where a distinct gap was identified.

### Added exercises

| Group | Exercises | Modes |
| --- | --- | --- |
| Chest | Wide-grip push-up, Tempo push-up, Pause push-up, Archer push-up | Gym, Home, Calisthenics |
| Chest | High-to-low cable fly | Gym |
| Back | Prone Y raise, Prone T raise, Prone W raise, Reverse snow angel | Gym, Home, Calisthenics |
| Back | Band face pull | Gym, Home with secure anchor |
| Back | Tuck front lever hold | Gym, Home and Calisthenics with pull-up bar |
| Shoulders | Pseudo planche push-up | Gym, Home, Calisthenics |
| Shoulders | Band lateral raise | Gym, Home with bands |
| Legs | Frog pump, Glute bridge march, Squat pulse, Jump squat, Cossack squat, Single-leg Romanian deadlift, Wall tibialis raise, Pistol squat | Gym, Home, Calisthenics with wall for tibialis raise |
| Legs | Band squat, Kettlebell goblet squat | Gym, Home with corresponding equipment |
| Legs | Single-leg leg press | Gym |
| Core | Plank reach, Side plank hip dips | Gym, Home, Calisthenics |

The additions include four advanced entries. Their guides describe prerequisites and controlled ranges. Home presets distinguish bands from bands with a secure anchor, and calisthenics equipment is stored separately from gym equipment. Exercise suggestions use the active equipment and difficulty. Existing saved records remain readable.

### Common activity additions

The added cardio entries are Brisk walking, Running, Treadmill walking, Stationary cycling, Rowing machine, Elliptical trainer and Stair climber. The mobility and yoga entries are Child's pose, Downward-facing dog, Cobra pose, Warrior I, Warrior II, Triangle pose, Tree pose, Seated forward fold and Sphinx pose. The Pilates entries are Pilates hundred, Pilates roll-up, Pilates single-leg stretch, Side-lying leg lift and Pilates swimming. The catalog has Cardio Starter, Mobility & Yoga Flow, Pilates Core Flow and Gym Cardio Circuit routines. Home equipment choices now include the five cardio machines.

## Animation

The new entries have authored pose paths and animation recipes. Tempo, pause, pulse and jump variations use distinct timing. The prone raises use fixed-length arm segments to avoid elbow flips. Side-plank dips use a stable knee bend direction. The mechanical checks sample the entire loop and test continuity and segment lengths. Rendering tests generate depth-tested sheets under `shared/build/reports/form-review`.

## Form capture

Users can record individual supported sets during a workout or from the review before saving. Android uses CameraX video capture and bundled ML Kit pose detection. iOS uses AVFoundation and Apple Vision. Both process camera frames locally, show a framing indicator and provide pause, resume, retry and skip controls. The iOS implementation joins recorded segments when a paused set is finished. Video is silent and temporary unless the user opts to keep it. Saved videos can be replayed or deleted from workout history.

The shared analyzer uses timestamped, confidence-filtered joint coordinates. It evaluates squat, push-up, curl, lunge, hinge, deadlift, pull-up and plank patterns with different rules. It estimates visible joint angles, range, repetition timing, selected alignment measures and bilateral curl timing when both arms are visible. Low confidence, missing movement range and unsupported variations produce limited reports without a score. The coach can summarize saved reports.

Single-camera 2D estimates cannot reliably assess depth, force, spinal motion, bar path, hand grip, knee valgus from a side view, or internal bracing. The system does not diagnose injury. The selected camera view is guided by the user and is not automatically verified.

## Verification

Focused host tests for the variation catalog, forensic rig and production polish regression passed. The complete host suite has not finished after the 21 common activity additions and shoulder correction.

The 432-entry catalog was sampled for joint continuity and segment lengths before the latest additions. The new 21 entries are being included in the updated video and trace audit. These measurements describe the procedural skeleton and do not establish clinical accuracy or rule out every possible mesh intersection.

The host mesh benchmark covered three exercises. Median mesh construction time across those measurements was 14.85 ms, with a maximum reported 95th percentile of 17.04 ms. These figures describe the host benchmark only. Camera processing is sampled at approximately 10 frames per second and runs locally. Recordings are kept in app-private storage and excluded from backup. The app relies on platform storage protection and does not implement separate video encryption.

Device testing is still required for camera permissions, interruptions, replay, real-world pose accuracy, heat, battery use and low-performance hardware. The iOS host and Swift bridge require an Xcode build and device testing. The Windows host cannot validate those paths. Unsupported or low-confidence movements are labeled as not analyzed.

## Animation video audit

Every catalog exercise has an MP4 audit video in output/motion-video-audit. The clips are rendered at 15 frames per second and show female front and male side views. A synchronized per-frame TSV contains joint angles and 3D coordinates for the trunk, head, shoulders, elbows, hands, hips, knees and ankles, with movement steps and floor clearance. The [local video index](../output/motion-video-audit/index.html) provides playback controls and links to measurements.

tools/analyze_motion_videos.py decodes each complete video. It checks decoded frame count, temporal continuity of measured joint angles and joint positions, loop-end image difference, and image motion in six upper, middle and lower body regions across the two views. The completed scan found zero flagged clips. Maximum frame-to-frame joint displacement was 0.191 m, maximum angle step was 34.74 degrees, and maximum loop-end image difference was 1.575 on the analyzer's 0–255 pixel scale. Twelve static holds are marked as expected holds. Signed trunk rotation and pelvis pitch are checked in their valid ±180-degree range, while flexion angles are checked from 0 to 180 degrees. These measurements describe the authored 3D animation. They do not claim optical human pose tracking or biomechanical certification. Image motion is a coarse screen-space measurement, and nonzero motion values do not by themselves prove correct technique.
