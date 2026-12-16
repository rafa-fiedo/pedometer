package app.pedometer.counting

import org.junit.Test
import kotlin.test.assertEquals

class CountingControllerTest {
    @Test
    fun cannotCountMeansNoMode() {
        assertEquals(CountingMode.NONE, countingMode(canCount = false, liveUpdates = true))
        assertEquals(CountingMode.NONE, countingMode(canCount = false, liveUpdates = false))
    }

    @Test
    fun liveUpdatesOnIsContinuous() =
        assertEquals(CountingMode.CONTINUOUS, countingMode(canCount = true, liveUpdates = true))

    @Test
    fun liveUpdatesOffIsPeriodic() =
        assertEquals(CountingMode.PERIODIC, countingMode(canCount = true, liveUpdates = false))
}
