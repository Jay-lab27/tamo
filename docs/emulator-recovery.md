# Medium Phone launch recovery

Android Studio reported that Medium Phone was already running as process 27916,
while ADB showed emulator-5554 offline. The build itself had succeeded.

Reconnecting ADB and requesting a graceful emulator stop did not recover it.
Only the verified Medium_Phone emulator/launcher processes were stopped. The
existing AVD was cold-booted without loading or saving a snapshot; no wipe-data
operation or snapshot deletion was used.

The AVD config now uses fastboot.forceColdBoot=yes and
fastboot.forceFastBoot=no to avoid restoring the previous state. Cold starts
can take longer than Quick Boot. Its original config is backed up under the
Git-ignored tmp/emulator-recovery directory.

The latest built APK, TAMO 0.12.0 / code 14, was installed with data retention.
ADB reported device online, sys.boot_completed=1, and MainActivity launch
Status: ok. TAMO was the resumed foreground activity with no AndroidRuntime
fatal exception observed. Existing training storage remained present.

Logs, the recovery result, a running-app screenshot and a private local copy of
the pre-update training storage are in tmp/emulator-recovery. Do not commit
that directory. No app source, Gradle version or emulator user data was reset.
