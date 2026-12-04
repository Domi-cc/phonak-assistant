package io.github.domicc.lara.shelly

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import io.github.domicc.lara.LaraApp
import io.github.domicc.lara.core.scan.ScanConfig

/**
 * Brings the listener service back without the owner: after the phone has started (Android
 * sends that only after the first unlock, this app does nothing before it), after an update of
 * the app, and on the periodic alarm.
 *
 * The alarm exists because Android forces a scan that has run for some minutes down to its
 * most frugal schedule (seen on the owner's phone on 2 December 2026, five minutes there), and
 * a scan that is registered anew before that keeps the mode it asked for
 * ([ScanConfig.refreshMinutes], "Scan erneuern" in the settings). It is off unless the owner
 * switches it on: the alarm wakes a sleeping phone, and registering anew is part of what a
 * measurement varies. Bluetooth switching off and on and a new process are noticed without it.
 * The alarm is exact where Android lets the app set exact alarms, because an inexact one may
 * come 75 % late (seen: 2 minutes became 3.5), which takes 4 minutes past the timeout. It is
 * armed once and re-armed when it fires, and of the kind that also fires in Doze, where Android
 * spaces such alarms about nine minutes apart; it wakes the phone for a moment and holds no
 * wake lock.
 */
class ListenerStarter : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> ListenerService.start(context, "boot")
            Intent.ACTION_MY_PACKAGE_REPLACED -> ListenerService.start(context, "app_update")
            ACTION_REFRESH -> {
                scheduleRefresh(context)
                ListenerService.refresh(context, "alarm")
            }
        }
    }

    companion object {
        private const val ACTION_REFRESH = "io.github.domicc.lara.action.REFRESH_SCAN"

        /** Arms the next refresh, replacing one that is already waiting; cancels it for 0 minutes. */
        fun scheduleRefresh(context: Context) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val intent = PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, ListenerStarter::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val minutes = LaraApp.instance.shellyStore.scan.value.refreshMinutes
            if (minutes <= 0) {
                alarms.cancel(intent)
                return
            }
            val at = SystemClock.elapsedRealtime() + minutes * 60_000L
            if (alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, intent)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, intent)
            }
        }
    }
}
