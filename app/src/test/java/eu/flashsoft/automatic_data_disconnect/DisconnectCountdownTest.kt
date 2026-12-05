package eu.flashsoft.automatic_data_disconnect

import org.junit.Test

import org.junit.Assert.*

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class DisconnectCountdownTest {
    @Test
    fun deadlineUsesTheConfiguredDuration() {
        assertEquals(901_000L, DisconnectCountdown.deadlineMillis(1_000L, 15))
    }

    @Test
    fun remainingTimeIsFormattedAsMinutesAndSeconds() {
        assertEquals("01:01", DisconnectCountdown.formatRemainingMillis(61_000L))
        assertEquals("00:00", DisconnectCountdown.formatRemainingMillis(999L))
    }

    @Test
    fun remainingTimeCanExceedOneHour() {
        assertEquals(
            "61:01",
            DisconnectCountdown.formatRemainingMillis(61 * 60_000L + 1_000L)
        )
    }
}