# Live Updates Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Split "Show step count" into a "Live updates" switch (runs the counting service) and a "Show step count" switch (whether its notification shows today's steps).

**Architecture:** A new `live_updates` setting decides the counting mode. The service picks one of two notifications under the same id: today's steps on the existing `steps` channel, or a minimal one on a new `background` channel. Settings links to that channel's page in Android so the user can block it.

**Tech Stack:** Kotlin, Jetpack Compose, DataStore Preferences, WorkManager, Robolectric tests.

**Spec:** `docs/superpowers/specs/2026-12-16-live-updates-design.md`

## Global Constraints

- Notification id stays `StepNotification.NOTIFICATION_ID` (1) for both notifications.
- New channel id `background`, name "Background counting", `IMPORTANCE_MIN`.
- `live_updates` with nothing stored falls back to the stored `show_step_count`, then to false.
- Copy: "Live updates" / "Widgets update every few seconds." / "Show step count" / "Today's steps in an always-on notification." / hide row "Android needs a small notification while live updates run. Hide it in Android settings" / note "With live updates off, the app updates its numbers about every 15 minutes and whenever you open it."
- No per-task commits: these files already carry the uncommitted Play services change. Commit once at the end, when the user says so.

## Review Focus

- An existing user with `show_step_count` on upgrades: live updates and the step count are both on (Task 1 test).
- "Show step count" changes while the service runs: the notification swaps channel without a restart (Task 3 test).
- Live updates off with the step count stored on: no service, the rollover alarm does not flush the service, the step count switch is greyed out (Task 2 and Task 4 tests).
- The user blocks the `background` channel and comes back to Settings: the hide row is gone (Task 4 test).
- The app's notifications are off entirely: the hide row is not shown (Task 4 test).

---

### Task 1: The live updates setting

**Files:**
- Modify: `app/src/main/java/app/pedometer/data/SettingsStore.kt`, `app/src/main/java/app/pedometer/data/StepRepository.kt`
- Test: `app/src/test/java/app/pedometer/data/StepRepositoryTest.kt`

**Interfaces:**
- Produces: `StepRepository.liveUpdates: Flow<Boolean>`, `suspend fun StepRepository.setLiveUpdates(on: Boolean)` (same on `SettingsStore`, key `live_updates`).

- [ ] **Step 1: Write the failing tests**
  - `liveUpdatesIsOffOnAFreshInstall`: `assertFalse(repo.liveUpdates.first())`.
  - `liveUpdatesFollowsAnEarlierStepCountSwitch`: `repo.setShowStepCount(true)` → `assertTrue(repo.liveUpdates.first())`.
  - `liveUpdatesPersistsOnItsOwn`: `setShowStepCount(true); setLiveUpdates(false)` → live false, step count still true.
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests "app.pedometer.data.StepRepositoryTest"`; expect compile failure on `liveUpdates`.
- [ ] **Step 3: Implement** `liveUpdates = preferences.map { it[LIVE_UPDATES] ?: it[SHOW_STEP_COUNT] ?: false }` and the setter, passed through the repository.
- [ ] **Step 4: Run** the same tests; expect PASS.

### Task 2: Live updates decides the counting mode

**Files:**
- Modify: `app/src/main/java/app/pedometer/counting/CountingController.kt`, `app/src/main/java/app/pedometer/counting/Rollover.kt`
- Test: `app/src/test/java/app/pedometer/counting/CountingControllerTest.kt`, `app/src/test/java/app/pedometer/counting/CountingModeSwitchTest.kt`

**Interfaces:**
- Consumes: `StepRepository.liveUpdates`, `setLiveUpdates`.
- Produces: `fun countingMode(canCount: Boolean, liveUpdates: Boolean): CountingMode`.

- [ ] **Step 1: Update the tests**: rename the parameter in `CountingControllerTest`; in `CountingModeSwitchTest` drive modes with `setLiveUpdates` instead of `setShowStepCount`, and add `liveUpdatesOffWithTheStepCountOnStaysPeriodic` (`setShowStepCount(true); setLiveUpdates(false); apply()` → `step-catch-up` active, no service start) and `rolloverWithLiveUpdatesOffDoesNotFlushTheService` (same settings, send the rollover broadcast, wait for the alarm, `assertNull(startedServiceClass())`).
- [ ] **Step 2: Run** `CountingModeSwitchTest` and `CountingControllerTest`; expect failures.
- [ ] **Step 3: Implement**: the controller reads `repository.liveUpdates`; `RolloverReceiver` branches on `liveUpdates`. Update the `CountingMode` docs.
- [ ] **Step 4: Run** both test classes; expect PASS.

### Task 3: The service shows one of two notifications

**Files:**
- Modify: `app/src/main/java/app/pedometer/counting/StepNotification.kt`, `app/src/main/java/app/pedometer/counting/StepCounterService.kt`, `app/src/main/res/values/strings.xml`
- Test: `app/src/test/java/app/pedometer/counting/StepCounterServiceTest.kt`

**Interfaces:**
- Produces: `StepNotification.BACKGROUND_CHANNEL_ID = "background"`, `StepNotification.STEPS_CHANNEL_ID = "steps"`, `fun StepNotification.buildBackground(context: Context): Notification`; `ensureChannel` creates both channels.

- [ ] **Step 1: Write the failing tests**
  - `withTheStepCountOffTheServiceShowsTheBackgroundNotification`: `setShowStepCount(false)` (with live on), start the service; `lastForegroundNotification.channelId == "background"`; the channel's importance is `IMPORTANCE_MIN`.
  - `switchingTheStepCountOnSwapsTheNotification`: start with it off, then `setShowStepCount(true)`; wait until the posted notification with id 1 has channel `steps`.
- [ ] **Step 2: Run** `StepCounterServiceTest`; expect failures.
- [ ] **Step 3: Implement**: the service's notification flow also combines `repository.showStepCount` and posts `build(...)` or `buildBackground(...)`; `enterForeground` uses the last choice. The background notification has title "Counting steps in the background", the footprints icon, the open-app intent, ongoing and silent. Channel name string `background_channel_name` = "Background counting".
- [ ] **Step 4: Run** `StepCounterServiceTest` and `StepNotificationTest`; expect PASS.

### Task 4: Settings and the Today hint

**Files:**
- Modify: `app/src/main/java/app/pedometer/ui/settings/SettingsUiState.kt`, `SettingsViewModel.kt`, `SettingsScreen.kt`, `app/src/main/java/app/pedometer/ui/today/TodayViewModel.kt`, `app/src/main/res/values/strings.xml`
- Test: `app/src/test/java/app/pedometer/ui/settings/SettingsUiStateTest.kt`, `app/src/test/java/app/pedometer/ui/AppUiTest.kt`

**Interfaces:**
- Consumes: `liveUpdates`, `setLiveUpdates`, `StepNotification.BACKGROUND_CHANNEL_ID`.
- Produces: `SettingsUiState.liveUpdates: Boolean`, `showPeriodicNote = !liveUpdates`, `offerToHideBackgroundNotification = liveUpdates && !showStepCount` (the screen also requires notifications on and the channel not blocked); `SettingsViewModel.setLiveUpdates(on: Boolean)` saves and calls `controller.apply()`.

- [ ] **Step 1: Write the failing tests**
  - `SettingsUiStateTest`: the note follows `liveUpdates`, not `showStepCount`; the hide offer only when live is on and the step count is off.
  - `AppUiTest.settingsShowsTheRowsAndSavesTheStepCountSwitch`: tap "Live updates" → note gone, `liveUpdates` true; the hide row shows; tapping it starts `Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS` with `EXTRA_CHANNEL_ID == "background"`; block that channel (importance `NONE`), pause and resume the activity → the row is gone.
  - `AppUiTest.hideRowNeedsNotifications`: with the app's notifications off, the row is not shown.
- [ ] **Step 2: Run** the two test classes; expect failures.
- [ ] **Step 3: Implement**: the new row above "Show step count"; the step count `SwitchRow` gets `enabled = liveUpdates`; the hide row checks `NotificationManagerCompat` and the channel's importance on resume, the way `NotificationsOffHint` does, and calls `StepNotification.ensureChannel` before opening the page. `TodayViewModel.notificationsWanted = (live && count) || alert`.
- [ ] **Step 4: Run** the two test classes; expect PASS.

### Task 5: Verify

- [ ] Run `./gradlew test assembleDebug assembleRelease`; expect BUILD SUCCESSFUL and 0 failures.
- [ ] Render Settings with live updates on and the step count off (throwaway Robolectric capture), check it against the spec's sketch, then delete the capture test.
