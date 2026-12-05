package eu.flashsoft.automatic_data_disconnect

import java.util.Locale
import java.util.concurrent.TimeUnit

internal object DisconnectCountdown {
    fun deadlineMillis(startedAtMillis: Long, durationMinutes: Int): Long =
        startedAtMillis + TimeUnit.MINUTES.toMillis(durationMinutes.toLong())

    fun formatRemainingMillis(remainingMillis: Long): String {
        val minutes = TimeUnit.MILLISECONDS.toMinutes(remainingMillis)
        val seconds = TimeUnit.MILLISECONDS.toSeconds(remainingMillis) % 60
        return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}
