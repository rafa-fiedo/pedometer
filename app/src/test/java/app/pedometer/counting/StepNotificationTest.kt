package app.pedometer.counting

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import app.pedometer.R
import app.pedometer.ui.MainActivity
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StepNotificationTest {
    /**
     * Android only brings the already-open app to the front when the tapped intent matches
     * the one the launcher icon used; any other intent stacks a second copy of the screen.
     */
    @Test
    fun tappingTheNotificationUsesTheSameIntentAsTheLauncherIcon() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StepNotification.ensureChannel(context)

        val notification = StepNotification.build(context, steps = 6_482, goal = 10_000)

        val intent = shadowOf(notification.contentIntent).savedIntent
        assertEquals(Intent.ACTION_MAIN, intent.action)
        assertTrue(intent.hasCategory(Intent.CATEGORY_LAUNCHER))
        assertEquals(MainActivity::class.java.name, intent.component?.className)
    }

    /**
     * A channel blocked before it ever carried a foreground service notification is
     * unblocked by Android on its first use, so it is only created once it is needed.
     */
    @Test
    fun theBackgroundChannelIsLeftUntilItIsNeeded() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = context.getSystemService(android.app.NotificationManager::class.java)
        StepNotification.ensureChannel(context)
        kotlin.test.assertNull(manager.getNotificationChannel(StepNotification.BACKGROUND_CHANNEL_ID))

        StepNotification.buildBackground(context)
        kotlin.test.assertNotNull(manager.getNotificationChannel(StepNotification.BACKGROUND_CHANNEL_ID))
    }

    @Test
    fun bothNotificationsShowTheFootprintsIcon() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StepNotification.ensureChannel(context)
        GoalNotification.ensureChannel(context)

        assertEquals(R.drawable.ic_footprints, StepNotification.build(context, steps = 6_482, goal = 10_000).smallIcon.resId)
        assertEquals(R.drawable.ic_footprints, GoalNotification.build(context, goal = 10_000).smallIcon.resId)
    }
}
