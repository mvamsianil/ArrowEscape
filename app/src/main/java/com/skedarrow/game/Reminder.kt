package com.skedarrow.game

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime

/**
 * A notification at 8 PM if the puzzle of the day is still open. The player has to turn it on. After [MAX_IGNORED]
 * reminders without a visit it stays quiet until the game is opened again.
 */
object Reminder {
    const val HOUR = 20
    const val MAX_IGNORED = 7
    /** Set on the intent of the notification, so the game opens the calendar. */
    const val OPEN_CALENDAR = "open_calendar"
    /** Trophies that need no more puzzles than this are named in the text. */
    private const val CLOSE = 5
    /** Android delivers the alarm within this time after 8, and later if the phone is asleep. */
    private const val WINDOW_MS = 10 * 60_000L

    private const val ON = "reminder"
    private const val IGNORED = "reminder_ignored"
    /** The day of the last reminder. */
    private const val LAST = "reminder_last"
    private const val CHANNEL = "daily"
    private const val NOTIFICATION = 1

    /** True while the game is on screen, when nobody needs a reminder. */
    var gameVisible = false

    /** The next 8 PM after [now]. */
    fun next(now: ZonedDateTime): ZonedDateTime {
        val today = now.toLocalDate().atTime(HOUR, 0).atZone(now.zone)
        return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(HOUR, 0).atZone(now.zone)
    }

    /**
     * True if the puzzle of [today] needs a reminder and hasn't had one: [last] is the day of the last one. An alarm
     * that comes after midnight is too late for the puzzle it was meant for.
     */
    fun due(now: ZonedDateTime, today: Long, log: DailyLog, ignored: Int, last: Long): Boolean =
        now.hour >= HOUR && last != today && !log.done(today) && ignored < MAX_IGNORED

    /** Names the goal that is closest. */
    fun text(today: Long, log: DailyLog): String {
        val month = Daily.month(today)
        val cleared = log.countIn(month)
        val days = month.lengthOfMonth()
        val trophy = Trophy.next(cleared, days)
        val missing = trophy?.let { it.needed(days) - cleared } ?: 0
        val streak = log.streak(today)
        return when {
            trophy != null && missing <= CLOSE ->
                "$missing more ${if (missing == 1) "puzzle" else "puzzles"} for your ${trophy.label.lowercase()} trophy."
            streak > 0 -> "Clear it to keep your $streak-day streak."
            else -> "Today's difficulty: ${Daily.tier(today).label}."
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences("skedarrow", Context.MODE_PRIVATE)

    private fun notifications(context: Context) = context.getSystemService(NotificationManager::class.java)

    /** True if the player turned the reminder on and Android lets the game show it. */
    fun isOn(context: Context) = prefs(context).getBoolean(ON, false) && notifications(context).areNotificationsEnabled()

    fun turn(context: Context, on: Boolean) {
        prefs(context).edit().putBoolean(ON, on).apply()
        schedule(context)
    }

    /** Called when the game is opened. */
    fun visited(context: Context) {
        if (prefs(context).getInt(IGNORED, 0) != 0) prefs(context).edit().remove(IGNORED).apply()
        notifications(context).cancel(NOTIFICATION)
        schedule(context)
    }

    /** Sets the alarm for the next 8 PM, or cancels it if the reminder is off. */
    fun schedule(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val alarm = PendingIntent.getBroadcast(
            context, 0, Intent(context, ReminderReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!prefs(context).getBoolean(ON, false)) { alarms.cancel(alarm); return }
        alarms.setWindow(AlarmManager.RTC_WAKEUP, next(ZonedDateTime.now()).toInstant().toEpochMilli(), WINDOW_MS, alarm)
    }

    fun remind(context: Context) {
        val prefs = prefs(context)
        val today = Daily.today()
        val log = DailyLog.read(prefs.all)
        val ignored = prefs.getInt(IGNORED, 0)
        if (gameVisible || !isOn(context) || !due(ZonedDateTime.now(), today, log, ignored, prefs.getLong(LAST, 0L))) return
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java).putExtra(OPEN_CALENDAR, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val manager = notifications(context)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Daily puzzle reminder", NotificationManager.IMPORTANCE_DEFAULT))
        manager.notify(
            NOTIFICATION, Notification.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Today's puzzle is waiting")
                .setContentText(text(today, log))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        )
        prefs.edit().putInt(IGNORED, ignored + 1).putLong(LAST, today).apply()
    }
}

/**
 * Runs at 8 PM. Android also calls it when alarms have to be set again: after a restart, an update or a new time. That
 * can be while the alarm of today is still waiting, so the reminder is checked then too.
 */
class ReminderReceiver : BroadcastReceiver() {
    @SuppressLint("UnsafeProtectedBroadcastReceiver") // not exported, so only Android and the game can call it
    override fun onReceive(context: Context, intent: Intent) {
        Reminder.remind(context)
        Reminder.schedule(context)
    }
}
