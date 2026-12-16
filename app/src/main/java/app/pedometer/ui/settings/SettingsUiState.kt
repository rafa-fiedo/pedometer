package app.pedometer.ui.settings

import app.pedometer.core.WeekStart
import app.pedometer.ui.dayName
import app.pedometer.ui.firstDayOfWeek
import app.pedometer.ui.formatSteps
import java.util.Locale

/** Everything the Settings screen displays. */
data class SettingsUiState(
    val goalText: String,
    /** The raw goal, used to prefill the goal dialog. */
    val goal: Int,
    val liveUpdates: Boolean,
    /** Only takes effect while [liveUpdates] is on; the switch is greyed out otherwise. */
    val showStepCount: Boolean,
    val goalAlertEnabled: Boolean,
    /** Whether to explain how counting works while live updates are off. */
    val showPeriodicNote: Boolean,
    /**
     * Whether to offer hiding the minimal notification the service needs while the step count
     * is off. The screen also checks that Android has not hidden it already.
     */
    val offerToHideBackgroundNotification: Boolean,
    /** Null when not set. */
    val heightCm: Int?,
    /** Null when not set. */
    val weightKg: Int?,
    val weekStart: WeekStart,
    /** The name of the day the phone's region starts weeks on, for the "Phone default" choice. */
    val phoneDefaultDay: String,
)

fun settingsUiState(
    goal: Int,
    liveUpdates: Boolean,
    showStepCount: Boolean,
    goalAlertEnabled: Boolean,
    heightCm: Int?,
    weightKg: Int?,
    weekStart: WeekStart,
    locale: Locale,
): SettingsUiState = SettingsUiState(
    goalText = "${formatSteps(goal, locale)} steps",
    goal = goal,
    liveUpdates = liveUpdates,
    showStepCount = showStepCount,
    goalAlertEnabled = goalAlertEnabled,
    showPeriodicNote = !liveUpdates,
    offerToHideBackgroundNotification = liveUpdates && !showStepCount,
    heightCm = heightCm,
    weightKg = weightKg,
    weekStart = weekStart,
    phoneDefaultDay = dayName(firstDayOfWeek(locale), locale),
)
