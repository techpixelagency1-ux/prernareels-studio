package com.prernareels.studio.notify

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.prernareels.studio.MainActivity
import com.prernareels.studio.R
import java.util.Calendar

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slotLabel = intent.getStringExtra("slot_label") ?: "Daily"
        val slotTime = intent.getStringExtra("slot_time") ?: ""
        ReminderScheduler.ensureChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            slotLabel.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val note = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.brand_logo)
            .setContentTitle("$slotLabel post is ready ($slotTime)")
            .setContentText("Open PrernaReels Studio to copy caption & share to Instagram.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(slotLabel.hashCode(), note)
    }
}

object ReminderScheduler {
    const val CHANNEL_ID = "prerna_daily_reminders"

    private val slots = listOf(
        Triple(8, 30, "Morning" to "08:30 AM"),
        Triple(13, 0, "Afternoon" to "01:00 PM"),
        Triple(18, 30, "Evening" to "06:30 PM"),
        Triple(21, 30, "Night" to "09:30 PM"),
    )

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Daily Post Reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Reminds you when your daily Instagram posts are ready to publish."
            }
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(ch)
        }
    }

    fun setRemindersEnabled(ctx: Context, enabled: Boolean) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        ensureChannel(ctx)
        slots.forEachIndexed { idx, (hour, min, pair) ->
            val (label, timeLabel) = pair
            val intent = Intent(ctx, ReminderReceiver::class.java).apply {
                putExtra("slot_label", label)
                putExtra("slot_time", timeLabel)
            }
            val pi = PendingIntent.getBroadcast(
                ctx,
                4000 + idx,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            if (enabled) {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, min)
                    set(Calendar.SECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis()) {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                }
                am.setInexactRepeating(
                    AlarmManager.RTC_WAKEUP,
                    cal.timeInMillis,
                    AlarmManager.INTERVAL_DAY,
                    pi,
                )
            } else {
                am.cancel(pi)
            }
        }
    }
}
