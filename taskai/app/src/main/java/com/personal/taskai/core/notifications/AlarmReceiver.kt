package com.personal.taskai.core.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.personal.taskai.MainActivity
import com.personal.taskai.R
import com.personal.taskai.TaskAiApplication

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            "com.personal.taskai.TASK_REMINDER" -> handleTaskReminder(context, intent)
            "com.personal.taskai.HABIT_REMINDER" -> handleHabitReminder(context, intent)
            "com.personal.taskai.MORNING_SUMMARY" -> handleMorningSummary(context, intent)
            Intent.ACTION_BOOT_COMPLETED -> rescheduleAlarms(context)
        }
    }

    private fun handleTaskReminder(context: Context, intent: Intent) {
        val taskTitle = intent.getStringExtra("task_title") ?: return
        val reminderMinutes = intent.getIntExtra("reminder_minutes", 15)
        showNotification(
            context = context,
            channelId = TaskAiApplication.CHANNEL_REMINDERS,
            notificationId = intent.getStringExtra("task_id").safeHashCode(),
            title = "En ${reminderMinutes} min",
            text = taskTitle
        )
    }

    private fun handleHabitReminder(context: Context, intent: Intent) {
        val habitName = intent.getStringExtra("habit_name") ?: return
        showNotification(
            context = context,
            channelId = TaskAiApplication.CHANNEL_REMINDERS,
            notificationId = intent.getStringExtra("habit_id").safeHashCode(),
            title = "¿Ya completaste tu hábito?",
            text = habitName
        )
    }

    private fun handleMorningSummary(context: Context, intent: Intent) {
        showNotification(
            context = context,
            channelId = TaskAiApplication.CHANNEL_SUMMARY,
            notificationId = "morning_summary".hashCode(),
            title = "Tu día en TaskAI",
            text = "Abre la app para ver tu resumen y tareas de hoy"
        )
    }

    private fun rescheduleAlarms(context: Context) {
        // WorkManager will handle rescheduling on boot
    }

    private fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        text: String
    ) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notificationId, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            manager.areNotificationsEnabled()
        ) {
            manager.notify(notificationId, notification)
        }
    }
}

private fun String?.safeHashCode(): Int = this?.hashCode() ?: 0
