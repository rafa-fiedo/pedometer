package app.pedometer.counting

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import app.pedometer.R
import app.pedometer.ui.appLaunchIntent
import app.pedometer.ui.formatSteps
import java.util.Locale

/**
 * The permanent, silent notification Android requires while the counting service runs. It
 * shows today's steps, or with the step count off a minimal note on its own channel, which
 * the user can block in Android's settings without stopping the service.
 */
object StepNotification {
    const val NOTIFICATION_ID = 1
    const val STEPS_CHANNEL_ID = "steps"
    const val BACKGROUND_CHANNEL_ID = "background"

    fun ensureChannel(context: Context) {
        val channel = NotificationChannel(
            STEPS_CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /**
     * Created only once it is needed: Android unblocks a channel the user blocked before it
     * ever carried a foreground service notification. Low importance, because Android raises
     * a foreground service channel below that to low anyway.
     */
    fun ensureBackgroundChannel(context: Context) {
        val channel = NotificationChannel(
            BACKGROUND_CHANNEL_ID,
            context.getString(R.string.background_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** Today's steps and the goal, on the "Step count" channel. */
    fun build(context: Context, steps: Int, goal: Int): Notification {
        val locale = Locale.getDefault()
        return base(context, STEPS_CHANNEL_ID)
            .setContentTitle(context.getString(R.string.notification_title, formatSteps(steps, locale)))
            .setContentText(context.getString(R.string.notification_text, formatSteps(goal, locale)))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    /** No step count, on the "Background counting" channel, which it creates if needed. */
    fun buildBackground(context: Context): Notification {
        ensureBackgroundChannel(context)
        return base(context, BACKGROUND_CHANNEL_ID)
            .setContentTitle(context.getString(R.string.background_notification_title))
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    private fun base(context: Context, channelId: String): NotificationCompat.Builder {
        val openApp = PendingIntent.getActivity(
            context,
            0,
            appLaunchIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_footprints)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
    }
}
