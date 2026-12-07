package com.hyperos.daywidget.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import com.hyperos.daywidget.data.ScheduleRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId

class BellTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                DayGlanceWidget().updateAll(context)
                BellAlarmScheduler.scheduleNextBell(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

object BellAlarmScheduler {
    fun scheduleNextBell(context: Context) {
        val now = LocalDateTime.now()
        val bells = ScheduleRepository.getBellsFor(now.dayOfWeek)
        val checkpoints = bells.flatMap { listOf(it.start, it.end) }
            .map { now.toLocalDate().atTime(it) }
            .filter { it.isAfter(now) }

        val nextTrigger = checkpoints.minOrNull() ?: now.plusDays(1).toLocalDate().atTime(7, 30)
        val triggerMs = nextTrigger.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BellTickReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        }
    }
}
