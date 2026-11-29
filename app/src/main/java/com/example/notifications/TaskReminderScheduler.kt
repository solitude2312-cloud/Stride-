package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.domain.StrideTask

object TaskReminderScheduler {
    const val CHANNEL_ID = "stride_task_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = mgr.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Task Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts for scheduled task start, 5 minutes remaining, and deadline."
                }
                mgr.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleForTask(context: Context, task: StrideTask) {
        ensureChannel(context)
        val now = System.currentTimeMillis()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val startCode = (task.id * 10 + 1).toInt()
        val fiveMinCode = (task.id * 10 + 2).toInt()
        val endCode = (task.id * 10 + 3).toInt()

        if (task.scheduledStartUtc > now + 5_000L) {
            scheduleOne(
                context = context,
                alarmManager = alarmManager,
                triggerAtUtc = task.scheduledStartUtc,
                requestCode = startCode,
                title = "Ready to start: ${task.title}",
                body = "${task.category.label} block is scheduled now. Tap to start the clock."
            )
        }

        val fiveMinBeforeEnd = task.effectiveEndUtc - 5 * 60_000L
        if (fiveMinBeforeEnd > now + 5_000L) {
            scheduleOne(
                context = context,
                alarmManager = alarmManager,
                triggerAtUtc = fiveMinBeforeEnd,
                requestCode = fiveMinCode,
                title = "5 minutes left: ${task.title}",
                body = "Wrap up and prepare your proof photo or screenshot."
            )
        }

        if (task.effectiveEndUtc > now + 5_000L) {
            scheduleOne(
                context = context,
                alarmManager = alarmManager,
                triggerAtUtc = task.effectiveEndUtc,
                requestCode = endCode,
                title = "Time up: ${task.title}",
                body = "Attach proof now or apply your single extension."
            )
        }
    }

    fun cancelForTask(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        listOf(1, 2, 3).forEach { offset ->
            val code = (taskId * 10 + offset).toInt()
            val intent = Intent(context, TaskReminderReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }

    private fun scheduleOne(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtUtc: Long,
        requestCode: Int,
        title: String,
        body: String
    ) {
        val intent = Intent(context, TaskReminderReceiver::class.java).apply {
            putExtra(TaskReminderReceiver.EXTRA_TITLE, title)
            putExtra(TaskReminderReceiver.EXTRA_BODY, body)
            putExtra(TaskReminderReceiver.EXTRA_NOTIF_ID, requestCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtUtc, pi)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtUtc, pi)
            }
        }
    }
}
