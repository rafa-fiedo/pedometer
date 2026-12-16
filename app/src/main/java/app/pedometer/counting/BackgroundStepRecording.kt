package app.pedometer.counting

import android.content.Context
import android.util.Log
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.fitness.FitnessLocal
import com.google.android.gms.fitness.LocalRecordingClient
import com.google.android.gms.fitness.data.LocalDataType

/**
 * Keeps the phone's step sensor counting while the app is not listening.
 *
 * On many phones the step sensor only counts while some app has it registered. The app
 * itself listens only in short bursts when it runs without its notification, so on its own
 * it would miss most steps. Google Fit used to keep the sensor on for everyone; this asks
 * Google Play services to do the same for this app.
 */
interface BackgroundStepRecording {
    /** Starts keeping the sensor on. Safe to call repeatedly. */
    fun start()

    /** Stops keeping the sensor on. */
    fun stop()
}

/**
 * [BackgroundStepRecording] through the Recording API of Google Play services. It needs no
 * Google account and no Google Fit app, and shows no notification. On a phone without a
 * recent enough Play services it does nothing.
 */
class PlayServicesStepRecording(context: Context) : BackgroundStepRecording {
    private val context = context.applicationContext

    override fun start() {
        if (!isAvailable()) {
            Log.i(TAG, "Google Play services cannot record steps on this phone")
            return
        }
        client().subscribe(LocalDataType.TYPE_STEP_COUNT_DELTA)
            .addOnFailureListener { Log.w(TAG, "Could not start recording steps", it) }
    }

    override fun stop() {
        if (!isAvailable()) return
        client().unsubscribe(LocalDataType.TYPE_STEP_COUNT_DELTA)
            .addOnFailureListener { Log.w(TAG, "Could not stop recording steps", it) }
    }

    private fun isAvailable(): Boolean =
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(
            context,
            LocalRecordingClient.LOCAL_RECORDING_CLIENT_STEPS_MIN_VERSION_CODE,
        ) == ConnectionResult.SUCCESS

    private fun client(): LocalRecordingClient = FitnessLocal.getLocalRecordingClient(context)

    private companion object {
        const val TAG = "StepRecording"
    }
}
