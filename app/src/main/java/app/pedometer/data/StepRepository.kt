package app.pedometer.data

import app.pedometer.core.BodySize
import app.pedometer.core.DayCount
import app.pedometer.core.Goal
import app.pedometer.core.WeekStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/** The single entry point the UI and the counting service use for step data and settings. */
class StepRepository(
    private val dao: StepDao,
    private val settings: SettingsStore,
) {
    /** Every recorded day, oldest first. */
    val days: Flow<List<DayCount>> = dao.observeDays().map { rows ->
        rows.map { DayCount(LocalDate.parse(it.date), it.steps) }
    }

    val goal: Flow<Int> = settings.goal

    val batteryPromptShown: Flow<Boolean> = settings.batteryPromptShown

    /** Applies a cumulative step sensor reading taken on [date]. */
    suspend fun recordReading(sensorValue: Long, bootCount: Int, date: LocalDate) {
        dao.record(sensorValue, bootCount, date.toString())
    }

    /** Adds steps directly, bypassing the sensor baseline. Used by the debug-only test receiver. */
    suspend fun addSteps(date: LocalDate, steps: Int) {
        dao.addSteps(date.toString(), steps)
    }

    suspend fun setGoal(goal: Int) {
        require(Goal.isValid(goal)) { "Goal must be from ${Goal.MIN} to ${Goal.MAX}, was $goal" }
        settings.setGoal(goal)
    }

    suspend fun markBatteryPromptShown() {
        settings.markBatteryPromptShown()
    }

    /** Whether the counting service runs, so steps and widgets update within seconds. */
    val liveUpdates: Flow<Boolean> = settings.liveUpdates

    /** Whether the counting service's notification shows today's steps. */
    val showStepCount: Flow<Boolean> = settings.showStepCount

    val goalAlertEnabled: Flow<Boolean> = settings.goalAlertEnabled

    /** The day the goal-reached notification was last sent, or null if never. */
    val lastGoalAlertDate: Flow<LocalDate?> = settings.lastGoalAlertDate

    suspend fun setLiveUpdates(on: Boolean) {
        settings.setLiveUpdates(on)
    }

    suspend fun setShowStepCount(show: Boolean) {
        settings.setShowStepCount(show)
    }

    suspend fun setGoalAlertEnabled(enabled: Boolean) {
        settings.setGoalAlertEnabled(enabled)
    }

    suspend fun markGoalAlertSent(date: LocalDate) {
        settings.markGoalAlertSent(date)
    }

    /** Height in cm, or null when not set. */
    val heightCm: Flow<Int?> = settings.heightCm

    /** Weight in kg, or null when not set. */
    val weightKg: Flow<Int?> = settings.weightKg

    /** Both measurements, or null while either is missing. */
    val bodySize: Flow<BodySize?> = combine(heightCm, weightKg) { height, weight -> BodySize.of(height, weight) }

    val weekStart: Flow<WeekStart> = settings.weekStart

    /** Null clears the height. */
    suspend fun setHeightCm(value: Int?) {
        require(value == null || value in BodySize.HEIGHT_RANGE) { "Height must be in ${BodySize.HEIGHT_RANGE}, was $value" }
        settings.setHeightCm(value)
    }

    /** Null clears the weight. */
    suspend fun setWeightKg(value: Int?) {
        require(value == null || value in BodySize.WEIGHT_RANGE) { "Weight must be in ${BodySize.WEIGHT_RANGE}, was $value" }
        settings.setWeightKg(value)
    }

    suspend fun setWeekStart(value: WeekStart) {
        settings.setWeekStart(value)
    }
}
