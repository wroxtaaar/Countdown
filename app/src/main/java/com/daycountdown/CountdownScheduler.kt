package com.daycountdown

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.ZonedDateTime

object CountdownScheduler {
    private const val CHANNEL_ID = "day_countdown"
    private const val NOTIF_ID = 1
    const val ACTION = "com.daycountdown.PHASE_CHANGE"

    // Change these two numbers if your routine changes.
    private const val WAKE_HOUR = 7   // 7 am
    // Day ends at midnight (12 am).

    private data class Phase(val isDay: Boolean, val endMillis: Long)

    private fun currentPhase(now: ZonedDateTime = ZonedDateTime.now()): Phase =
        if (now.hour >= WAKE_HOUR) {
            // Waking day: counts down to the next midnight.
            val end = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            Phase(true, end.toInstant().toEpochMilli())
        } else {
            // 12 am to 7 am: counts down to the start of the next day.
            val end = now.toLocalDate().atTime(WAKE_HOUR, 0).atZone(now.zone)
            Phase(false, end.toInstant().toEpochMilli())
        }

    /** Posts the right countdown for right now and schedules the next switch. */
    fun apply(context: Context) {
        val phase = currentPhase()
        post(context, phase)
        scheduleNext(context, phase.endMillis + 1000)
    }

    private fun post(context: Context, phase: Phase) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Day countdown", NotificationManager.IMPORTANCE_LOW).apply {
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                setShowBadge(false)
            }
        )

        val remaining = (phase.endMillis - System.currentTimeMillis()).coerceAtLeast(1000)
        val views = RemoteViews(context.packageName, R.layout.notif_countdown).apply {
            setTextViewText(
                R.id.title,
                if (phase.isDay) "Left in today’s waking hours" else "Rest time. Your day starts in"
            )
            setChronometerCountDown(R.id.chrono, true)
            setChronometer(R.id.chrono, SystemClock.elapsedRealtime() + remaining, null, true)
        }

        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_hourglass)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(views)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setTimeoutAfter(remaining)
            .setContentIntent(open)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID, notification)
    }

    private fun scheduleNext(context: Context, triggerAt: Long) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, PhaseReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }
}
