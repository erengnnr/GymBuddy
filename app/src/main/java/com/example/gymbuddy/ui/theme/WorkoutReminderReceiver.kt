package com.example.gymbuddy

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build

class WorkoutReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val dayName = intent.getStringExtra(EXTRA_DAY_NAME) ?: "Antrenman"
        val dateKey = intent.getStringExtra(EXTRA_DATE_KEY) ?: ""

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(notificationManager)

        val openIntent = Intent(context, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("START_TAB", 2)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            dateKey.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val message = "Yarın $dayName günün var, şimdiden kolay gelsin."
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }

        val notification = builder
            .setSmallIcon(R.drawable.ic_workout)
            .setContentTitle("GymBuddy")
            .setContentText(message)
            .setStyle(Notification.BigTextStyle().bigText(message))
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)
            .setColor(Color.parseColor("#FFD54A"))
            .build()

        notificationManager.notify(dateKey.hashCode(), notification)
    }

    private fun ensureChannel(notificationManager: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Antrenman Hatırlatıcıları",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Planlanan antrenman günleri için hatırlatmalar"
        }
        notificationManager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "gymbuddy_workout_reminders"
        const val EXTRA_DAY_NAME = "extra_day_name"
        const val EXTRA_DATE_KEY = "extra_date_key"
    }
}
