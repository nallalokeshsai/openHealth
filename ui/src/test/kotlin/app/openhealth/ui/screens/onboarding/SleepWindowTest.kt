package app.openhealth.ui.screens.onboarding

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SleepWindowTest {
    @Test
    fun `duration crosses midnight`() {
        assertEquals(8, SleepWindow.duration(23, 7))
        assertEquals(6, SleepWindow.duration(1, 7))
        assertEquals(10, SleepWindow.duration(20, 6))
    }

    @Test
    fun `every offered wake time gives a sensible night`() {
        SleepWindow.bedtimeHours.forEach { bed ->
            val options = SleepWindow.wakeOptions(bed)
            assertTrue(options.isNotEmpty(), "no wake option for $bed")
            options.forEach {
                assertTrue(
                    SleepWindow.duration(bed, it) in
                        SleepWindow.MIN_SLEEP_HOURS..SleepWindow.MAX_SLEEP_HOURS,
                )
            }
        }
    }

    @Test
    fun `a wake time that still fits is kept`() {
        assertEquals(7, SleepWindow.coerceWake(23, 7))
    }

    @Test
    fun `a wake time that no longer fits moves to the nearest one that does`() {
        // Bed at 4 AM cannot wake at 3 or 4 AM; 7 AM is the first night of 3 hours or more.
        assertEquals(7, SleepWindow.coerceWake(4, 3))
        assertTrue(SleepWindow.coerceWake(18, 12) in SleepWindow.wakeOptions(18))
    }
}
