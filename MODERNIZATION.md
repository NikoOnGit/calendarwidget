# Android modernization plan and progress

Last updated: 2026-12-30

## Current status

- **Assessment:** Phase 1 build migration and Phase 2 permissions/setup are
  implemented. The user reports that the debug APK is installed on a test
  device and the widget looks good. Phase 3 is in progress on `dev/wip`.
- **Clone:** The chosen base, `master`, is at `382bd0e` (2012-05-31). It used
  the Eclipse-era Android build system and declared minimum API 8.
- **Existing work:** `origin/Android11_Update` is one commit ahead of `master`
  and adds a Gradle-based project targeting API 36 with minimum API 26 while
  retaining the original project files. A debug APK builds successfully from an
  isolated copy using Android Studio's JDK 21 and Gradle 8.8. The initial
  offline build lacked cached dependencies; the subsequent online build
  succeeded. Runtime behavior remains unverified.
- **GitHub:** The remote is `NikoOnGit/calendarwidget`. Earlier work was
  local-only; the user subsequently authorized a commit and push to `dev/wip`.
- **Environment:** Java 11 is on PATH; Android Studio's JDK 21 at
  `C:\Program Files\Android\openjdk\jdk-21.0.8` was used for builds. No
  `gradle` or `sdkmanager` executable was found on PATH; the Gradle wrapper
  works. Android SDK platforms through `android-37.0` are installed. An
  Android 16 (API 36) emulator was connected for Phase 3 instrumentation tests.
- **Platform target:** The build compiles and targets Android 17 (API 37).
  Runtime compatibility remains to be verified. As of this assessment, Google
  Play requires target API 36 or higher for new apps and updates.
- **Scope:** Support Android 8 (API 26) and newer. Distribute as an APK for
  now; Google Play is a possible future option, not the current target.

## Working agreement

- Work in small, reviewable steps and keep this plan and progress up to date.
- Continue on the user-selected `dev/wip` branch in the existing checkout; do
  not create worktrees or branches.
- The user authorized committing and pushing this work to `dev/wip`. Use only
  the NikoOnGit account and commit identity; do not change global Git settings.
- Preserve existing installations, settings, and user data. Verify package
  identity, signing, upgrade behavior, and preferences before claiming an
  existing installation can be updated. The agreed minimum API 26 excludes
  devices running earlier Android versions.
- Test relevant changes, record what remains unverified, and distinguish agent
  verification from actions that need the user.

## Phases

### 1. Baseline and build migration

**Status:** Build migration complete. GitHub branch `dev/01-build-baseline`
contains the Phase 1 commit `0ded409`.

The master-based project now uses Android Gradle Plugin 9.3.1 and Gradle 9.5.0,
with the original Java and resource directories retained. The wrapper was
initially reused from `Android11_Update` and regenerated for Gradle 9.5.0.
The manifest declares exported widget receivers as required for the modern
target. The application ID and version remain unchanged.

**Evidence:** A clean debug build succeeded using Android Studio's JDK 21. APK
metadata confirms package `de.antonwolf.agendawidget`, minimum API 26, and
target API 37. The legacy sources and Gradle build report deprecation warnings.
The APK is a build baseline, not a confirmed working widget: calendar runtime
permissions are covered by Phase 2, while refresh reliability continues in
Phase 3.

**Build:** Install a compatible JDK (17 or newer) and Android SDK platform 37,
and set `JAVA_HOME` and `ANDROID_HOME` to their locations. On Windows run
`.\gradlew.bat clean assembleDebug`; on macOS/Linux run
`./gradlew clean assembleDebug`. Gradle downloads its configured distribution
and dependencies when they are not cached. The debug APK is written to
`build/outputs/apk/debug/AgendaWidget-debug.apk`.

### 2. Permissions and widget setup

**Status:** Implemented in the Phase 2 commits through `56ed29e` on
`dev/wip`; `dev/02-permissions-setup` and `origin/dev/02-permissions-setup`
also point at the completed work.

The widget now shows an actionable calendar-access prompt when permission is
missing. Users can grant access, decline, retry, or open app settings; granting
access refreshes all existing widget instances. Deleting a widget no longer
queries calendars when permission is missing, and leaves other widgets'
preferences intact. Widget pending intents are immutable; the event alarm path
was replaced during Phase 3.

**Agent verified:** On a newly created, isolated Android 16 emulator, widget
placement, denial, retry, repeated denial, grant, revocation followed by a
widget tap, recovery through app settings, and refreshing two widgets after a
grant. A focused instrumentation test passed for deleting a widget without
calendar access while preserving another widget's settings. Both debug APKs
build. Lint reports the same 43 pre-existing missing-translation errors and
45 warnings; compared with Phase 1, two pending-intent errors were resolved and
no findings were added.

On a separate Android 16 emulator with two synthetic local calendars and one
appointment in each, both appointments appeared after permission was granted.
Disabling one calendar hid only its appointment; the selection persisted after
reopening settings, and re-enabling it restored the appointment.

**User review:** The user installed the APK on an attached test device and
reported that the widget looks good. Device version and specific scenarios
were not provided.

**Still unverified:** Android 8 and Android 17 devices, synced real-world
calendar events, translated prompt text on devices, and updating an existing
installation with its original signing key and data. Permission revocation may
leave previously rendered content visible until the widget is tapped or
updated. Additional background refresh verification remains Phase 3 work. Do
not install the debug APK over an existing installation without first
verifying upgrade compatibility.

Implement a current calendar runtime-permission flow, including denial and
recovery; review widget configuration, exported components, explicit intents,
and pending-intent mutability. Ensure a usable and informative state when
calendar access is unavailable.

**Done when:** Widget placement, permission grant/denial/regrant, configuration,
and calendar selection are verified on supported Android versions.

### 3. Reliable updates and calendar behavior

**Status:** In progress on the existing `dev/wip` branch, as requested.

**Implemented locally (2026-12-30):**

- Replaced the background `IntentService` with a `JobService`; widget
  broadcasts, settings changes, and permission grants now schedule a refresh
  job rather than starting a background service directly.
- Replaced the process-lifetime calendar `ContentObserver` with a
  `JobScheduler` content trigger on `content://com.android.calendar`, debounced
  by 30 seconds and capped at a 5-minute delay.
- Replaced event-end alarms that started a service with a scheduled job. Each
  refresh updates all widgets and schedules the earliest next event boundary
  across them; the platform may run it later than requested.
- The first refresh cancels legacy service alarms for installed widgets.
- A private manifest receiver requests a refresh after boot, date changes, and
  wall-clock/time-zone changes so event times can be recalculated.
- Calendar instances now request the event-specific `eventColor` column when
  available. A missing or null event color falls back to the existing calendar
  color; providers that reject the optional column are queried again without
  it. Color is display metadata, not a person identifier.
- Each widget can independently mark calendars as holiday calendars and choose
  a holiday color (red, orange, yellow, green, blue, or purple). For marked
  calendars that widget uses its chosen holiday color; otherwise event-specific
  provider color and then calendar color are used. Existing event-color
  visibility remains a separate setting.

**Decisions for review:** Use three app-wide job IDs for immediate refresh,
calendar changes, and next-event time. A job refreshes all current widgets so a
single timer can target the earliest relevant event. Do not promise exact
refresh timing. Jobs are not persisted across device reboot; the new boot and
clock-change receiver requests rescheduling, but that recovery path has not been
verified end-to-end.

**Agent verified:** `connectedDebugAndroidTest` passed all eight tests on the
Android 16 API 36 emulator, covering job configuration, calendar-change
trigger URI, receiver declaration, holiday/event/calendar color precedence,
and widget-preference preservation. The connected test task also targeted the
attached SM-T630; its permission-dependent test was skipped because calendar
permission was already granted. Gradle installed/updated the debug and
instrumentation APKs there; no uninstall was performed. Do not repeat
multi-device instrumentation without explicitly limiting the target to the
emulator. Subsequent source-only cleanup made preference-key formatting
locale-invariant and changed opaque color literals to equivalent six-digit RGB
form; instrumentation was not rerun after that cleanup.

`lintDebug` reports 43 existing missing-translation errors and 44 warnings,
unchanged from the prior Phase 3 lint run. The latest combined lint/build
command stopped at lint before `assembleDebug`; the separate
`assembleDebug` task then succeeded. The resulting debug APK is
`build/outputs/apk/debug/AgendaWidget-debug.apk` (996,298 bytes).

**Still unverified:** End-to-end JobScheduler execution and calendar-provider
change delivery with an installed widget; process death and reboot recovery;
provider-specific event colors on real synced calendars; recurring/all-day
events and time-zone changes; birthdays and per-widget settings; Android 8 and
Android 17 devices; and upgrades of an existing installation with its original
signing key and preferences. No existing installation was uninstalled.

**Done when:** Widget updates and event rendering work across app/process
restarts and relevant calendar/time changes, with focused regression tests and
documented refresh limitations.

### 4. Compatibility and release readiness

Continue Phase 4 on the user-selected `dev/wip` branch.

Test supported Android versions and current Android 17, including multiple
widget sizes, launchers, device configuration changes, permission changes,
accessibility, and localization. Fix migration regressions, run automated
checks, and document build, installation, and any distribution requirements.
Assess upgrade compatibility if an existing installed app is in scope.

**Done when:** The agreed test matrix passes, known limitations are recorded,
and an installable build is produced. Publication, signing, commits and pushes
require separate authorization where applicable.

## Feature status

- **Shared-calendar event colors:** Implemented locally using event-specific
  provider colors when available, with calendar color as fallback. Real
  provider/device validation remains pending; colors do not identify people.
- **Holiday calendar colors:** Implemented locally per widget with independent
  calendar selection and a six-color palette. Holiday color takes precedence
  for events from selected calendars. Automated precedence and preference
  cleanup tests passed; actual holiday-calendar settings and rendering remain
  unverified end-to-end.

## Decisions and blockers

- **Agent:** Continue verifying widget refresh and compatibility behavior on
  available emulators; report where real devices or existing installations
  require user review.
- **User review:** If an upgrade of an existing installation is needed, verify
  package signing compatibility and preserved settings first. Never request or
  share private signing keys.

## References

- [Android 17](https://developer.android.com/about/versions/17)
- [Android background execution limits](https://developer.android.com/about/versions/oreo/background)
- [Google Play target API requirements](https://developer.android.com/google/play/requirements/target-sdk)
