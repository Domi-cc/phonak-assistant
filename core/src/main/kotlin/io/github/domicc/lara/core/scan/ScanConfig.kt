package io.github.domicc.lara.core.scan

/**
 * How much of the time the phone listens for advertisements, in Android's three steps. A mode
 * is a request: what the radio really does also depends on the display, on the app's standing
 * and on how long the scan has run. The numbers below are read from the Android 17 source for
 * an app with a foreground service and the display off. On the owner's phone a scan older than
 * five minutes is forced down to the first of them, whatever it asked for (seen on 2 December
 * 2026); the hourly scan allowance of the same source is the other regime and was not seen.
 *
 * @param word the name used in the preferences, in the journal and in commands
 */
enum class ScanMode(val word: String) {
    /** Half a second in ten. */
    LOW_POWER("low_power"),

    /** About a quarter of the time (183 ms in 730 ms), which no press of the remote slips through. */
    BALANCED("balanced"),

    /** All the time. */
    LOW_LATENCY("low_latency");

    companion object {
        fun fromWord(word: String?): ScanMode? = entries.firstOrNull { it.word == word }
    }
}

/**
 * The scan settings the owner can change, so that each of them can be measured against the
 * others. The defaults spend allowance only while a session listens to the remote, which is
 * when a missed press is noticed at once.
 *
 * @param idle the mode while no session listens to the remote
 * @param session the mode while a remote session or a count session is open, and for a few
 * seconds after it
 * @param passive hand over every advertisement at once (true), or only together with the
 * answer to Android's scan request (false, Android's default). Users of this remote report
 * that most presses get lost the second way; the switch exists to measure exactly that.
 * @param rescue also register the second scan that delivers through a broadcast and so reaches
 * the app when its process is gone. Off by default: it draws on the same allowance.
 * @param refreshMinutes how often the scans are registered anew; 0 for never. On the owner's
 * phone Android forces a scan that has run for five minutes down to the most frugal schedule
 * (`dumpsys bluetooth_manager` marks it "(Forced)", seen on 2 December 2026), so a mode above
 * [ScanMode.LOW_POWER] only lasts while the scan is renewed more often than that
 * (`core/screen/IdleScanEffect` has the words the settings page shows for each pair). Off by
 * default until a measurement shows that presses then get through: the alarm behind it wakes a
 * sleeping phone, and results are only comparable at the same value.
 */
data class ScanConfig(
    val idle: ScanMode = ScanMode.LOW_POWER,
    val session: ScanMode = ScanMode.BALANCED,
    val passive: Boolean = true,
    val rescue: Boolean = false,
    val refreshMinutes: Int = DEFAULT_REFRESH_MINUTES,
) {
    fun modeFor(sessionOpen: Boolean): ScanMode = if (sessionOpen) session else idle

    companion object {
        const val DEFAULT_REFRESH_MINUTES = 0
        const val MAX_REFRESH_MINUTES = 24 * 60

        /**
         * How long the scan stays in its session mode after a session has closed. A change of
         * mode is a scan start, and [ScanStartBudget] allows four of them in thirty seconds.
         * With this long between the way into the session mode and the way back, sessions
         * alone never use the budget up, however quickly they follow each other (other scan
         * starts, from the screen or a changed setting, still can). And a session that opens
         * within this time costs no start at all.
         */
        const val SESSION_LINGER_MS = 15_000L
    }
}
