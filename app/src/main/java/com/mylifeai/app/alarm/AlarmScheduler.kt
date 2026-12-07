package com.mylifeai.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

class AlarmScheduler(private val context: Context) {
    private val prefs = context.getSharedPreferences("alarm_settings", Context.MODE_PRIVATE)

    fun schedule(hour: Int, minute: Int): Boolean {
        val manager = context.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) return false

        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        prefs.edit().putBoolean(KEY_ENABLED, true).putInt(KEY_HOUR, hour).putInt(KEY_MINUTE, minute).apply()
        val operation = alarmPendingIntent()
        manager.setAlarmClock(AlarmManager.AlarmClockInfo(target.timeInMillis, operation), operation)
        return true
    }

    fun cancel() {
        context.getSystemService(AlarmManager::class.java).cancel(alarmPendingIntent())
        prefs.edit().putBoolean(KEY_ENABLED, false).apply()
    }

    fun restoreIfNeeded() {
        if (prefs.getBoolean(KEY_ENABLED, false)) schedule(prefs.getInt(KEY_HOUR, 6), prefs.getInt(KEY_MINUTE, 0))
    }

    fun isEnabled(): Boolean = prefs.getBoolean(KEY_ENABLED, false)
    fun savedTime(): Pair<Int, Int> = prefs.getInt(KEY_HOUR, 6) to prefs.getInt(KEY_MINUTE, 0)

    private fun alarmPendingIntent(): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
        return PendingIntent.getBroadcast(context, REQUEST_CODE, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        private const val REQUEST_CODE = 1907
        private const val KEY_ENABLED = "enabled"
        private const val KEY_HOUR = "hour"
        private const val KEY_MINUTE = "minute"
    }
}
