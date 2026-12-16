package app.pedometer.counting

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import app.pedometer.data.StepRepository
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

enum class CountingMode {
    /** The phone has no step sensor, or the app may not read it yet. */
    NONE,

    /**
     * Live updates: the foreground service, with its permanent notification, records every
     * step at once.
     */
    CONTINUOUS,

    /**
     * No notification; steps are collected by a background job about every 15 minutes, while
     * Google Play services keeps the step sensor counting in between.
     */
    PERIODIC,
}

fun countingMode(canCount: Boolean, liveUpdates: Boolean): CountingMode = when {
    !canCount -> CountingMode.NONE
    liveUpdates -> CountingMode.CONTINUOUS
    else -> CountingMode.PERIODIC
}

/**
 * Puts the app into the counting mode the "Live updates" setting asks for. Safe to call
 * repeatedly; it is called when the app opens, after a reboot and when the setting changes.
 */
class CountingController(
    private val context: Context,
    private val repository: StepRepository,
    private val backgroundRecording: BackgroundStepRecording = PlayServicesStepRecording(context),
) {
    suspend fun apply() {
        val mode = countingMode(
            canCount = StepCounterService.canCount(context),
            liveUpdates = repository.liveUpdates.first(),
        )
        val workManager = WorkManager.getInstance(context)
        when (mode) {
            CountingMode.NONE -> {
                backgroundRecording.stop()
                StepCounterService.requestStop(context)
                cancelCatchUp(workManager)
            }
            CountingMode.CONTINUOUS -> {
                // Also here, so steps still count if Android ever kills the service.
                backgroundRecording.start()
                cancelCatchUp(workManager)
                StepCounterService.start(context, repository.showStepCount.first())
            }
            CountingMode.PERIODIC -> {
                // The catch-up job reads the sensor only briefly, so something else has to
                // keep it counting in between.
                backgroundRecording.start()
                StepCounterService.requestStop(context)
                workManager.enqueueUniquePeriodicWork(
                    CATCH_UP_WORK,
                    // KEEP: re-applying must not restart the 15-minute interval each time.
                    ExistingPeriodicWorkPolicy.KEEP,
                    PeriodicWorkRequestBuilder<StepCatchUpWorker>(CATCH_UP_MINUTES, TimeUnit.MINUTES).build(),
                )
                // One run straight away: this is the reading after a reboot and right after
                // live updates are switched off.
                workManager.enqueueUniqueWork(
                    CATCH_UP_NOW_WORK,
                    ExistingWorkPolicy.REPLACE,
                    OneTimeWorkRequestBuilder<StepCatchUpWorker>().build(),
                )
                // In continuous mode the service schedules this alarm itself.
                scheduleRolloverAlarm(context)
            }
        }
    }

    private fun cancelCatchUp(workManager: WorkManager) {
        workManager.cancelUniqueWork(CATCH_UP_WORK)
        workManager.cancelUniqueWork(CATCH_UP_NOW_WORK)
    }

    private companion object {
        const val CATCH_UP_WORK = "step-catch-up"
        const val CATCH_UP_NOW_WORK = "step-catch-up-now"

        // The shortest interval Android allows for periodic background work.
        const val CATCH_UP_MINUTES = 15L
    }
}
