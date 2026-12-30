# Android modernization plan and progress

Last updated: 2026-12-30

## Current status

- **Assessment:** Phase 1 build migration is complete. Phase 2 is in progress;
  the user reports that the debug APK is installed on a test device and the
  widget looks good.
- **Clone:** The chosen base, `master`, is at `382bd0e` (2012-05-31). It used
  the Eclipse-era Android build system and declared minimum API 8.
- **Existing work:** `origin/Android11_Update` is one commit ahead of `master`
  and adds a Gradle-based project targeting API 36 with minimum API 26 while
  retaining the original project files. A debug APK builds successfully from an
  isolated copy using Android Studio's JDK 21 and Gradle 8.8. The initial
  offline build lacked cached dependencies; the subsequent online build
  succeeded. Runtime behavior remains unverified.
- **GitHub:** The remote is `NikoOnGit/calendarwidget`. A stored `NikoOnGit`
  credential has been verified with `ADMIN` access. This session provides
  `github-niko.ps1` and `git-niko.ps1` in its artifact folder for isolated
  GitHub and Git commands. Ordinary commands still inherit the session's
  `nhorvat-gms-development` credential; do not use them for GitHub operations.
  Global and shared Git settings were not changed.
- **Environment:** Java 11 is on PATH, while Android Studio supplies a working
  JDK 21. No `gradle` or `sdkmanager` executable was found on PATH; the
  new Gradle wrapper works. Android SDK platforms through `android-37.0` are
  installed; `adb devices` reported no connected devices. An emulator or device
  still needs to be verified.
- **Platform target:** The build compiles and targets Android 17 (API 37).
  Runtime compatibility remains to be verified. As of this assessment, Google
  Play requires target API 36 or higher for new apps and updates.
- **Scope:** Support Android 8 (API 26) and newer. Distribute as an APK for
  now; Google Play is a possible future option, not the current target.

## Working agreement

- Work in small, reviewable steps and keep this plan and progress up to date.
- Use one phase-named development branch per phase and do not create new
  worktrees. This session is already a worktree; continuing in the existing
  checkout requires a session opened there.
- Commit only when requested, ask before each push, and identify useful commit
  checkpoints. Create phase branches from the agreed integration point.
- For the current unattended work, the user authorized commits and pushes
  when useful, and autonomous decisions to be recorded for later review.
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
permissions and background execution still require phases 2 and 3.

**Build:** Install a compatible JDK (17 or newer) and Android SDK platform 37,
and set `JAVA_HOME` and `ANDROID_HOME` to their locations. On Windows run
`.\gradlew.bat clean assembleDebug`; on macOS/Linux run
`./gradlew clean assembleDebug`. Gradle downloads its configured distribution
and dependencies when they are not cached. The debug APK is written to
`build/outputs/apk/debug/AgendaWidget-debug.apk`.

### 2. Permissions and widget setup

**Status:** In progress on local branch `dev/02-permissions-setup`, tracking
the GitHub branch created from Phase 1 commit `0ded409`. No new worktree was
created.

The widget now shows an actionable calendar-access prompt when permission is
missing. Users can grant access, decline, retry, or open app settings; granting
access refreshes all existing widget instances. Deleting a widget no longer
queries calendars when permission is missing, and leaves other widgets'
preferences intact. Widget and alarm pending intents are immutable.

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
updated. Reliable background refresh remains Phase 3 work. Do not install the
debug APK over an existing installation without first verifying upgrade
compatibility.

Implement a current calendar runtime-permission flow, including denial and
recovery; review widget configuration, exported components, explicit intents,
and pending-intent mutability. Ensure a usable and informative state when
calendar access is unavailable.

**Done when:** Widget placement, permission grant/denial/regrant, configuration,
and calendar selection are verified on supported Android versions.

### 3. Reliable updates and calendar behavior

**Proposed branch:** `dev/03-widget-updates`

Replace or adapt legacy background service, observer, and alarm behavior to
current Android background execution limits. Retain appropriate refresh
behavior without promising exact timing that the platform cannot guarantee.
Review calendar queries, recurring and all-day events, time zones, birthdays,
and per-widget settings.

**Investigation:** Widget updates currently start an `IntentService` directly,
including from widget broadcasts. Android 8 and later restrict background
services, so these requests can fail when the app is idle. Calendar change
observers exist only while the app process remains alive. The existing
per-widget alarm is inexact, and all widget providers request a four-hour
periodic update. Refresh behavior after process death, restart, calendar
changes, and time-zone changes still needs implementation and device testing;
the periodic update alone is not evidence that these cases work.

**Decision for review:** A system-scheduled job is a candidate for replacing
the background service, but its scheduling, calendar change triggers, power
limitations, and multi-widget behavior must be verified before choosing the
final approach. No exact refresh timing is promised.

**Done when:** Widget updates and event rendering work across app/process
restarts and relevant calendar/time changes, with focused regression tests and
documented refresh limitations.

### 4. Compatibility and release readiness

**Proposed branch:** `dev/04-compatibility-release`

Test supported Android versions and current Android 17, including multiple
widget sizes, launchers, device configuration changes, permission changes,
accessibility, and localization. Fix migration regressions, run automated
checks, and document build, installation, and any distribution requirements.
Assess upgrade compatibility if an existing installed app is in scope.

**Done when:** The agreed test matrix passes, known limitations are recorded,
and an installable build is produced. Publication, signing, commits and pushes
require separate authorization where applicable.

## Feature ideas

- **Shared-calendar event colors:** Reflect individual appointment colors in
  the widget so people can distinguish their appointments within a shared
  calendar, rather than showing only the calendar's color. Investigate whether
  the calendar provider exposes those colors and agree on the display and
  fallback behavior before implementation.

## Decisions and blockers

- **Agent:** Verify widget behavior on a suitable emulator or device and assess
  upgrade compatibility, signing, and settings preservation.
- **User:** Provide access to an appropriate test device or emulator and,
  when available, the existing app's signing information. Do not share private
  keys or credentials in chat.

## References

- [Android 17](https://developer.android.com/about/versions/17)
- [Android background execution limits](https://developer.android.com/about/versions/oreo/background)
- [Google Play target API requirements](https://developer.android.com/google/play/requirements/target-sdk)
