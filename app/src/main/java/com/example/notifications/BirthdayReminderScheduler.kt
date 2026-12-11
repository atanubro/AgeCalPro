package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.SavedBirthdayEntity
import com.example.domain.calendar.AgeCalculators
import com.example.domain.calendar.GregorianDate
import com.example.domain.calendar.LeapDayConvention
import java.util.Calendar

object BirthdayReminderScheduler {
    const val CHANNEL_ID = "agecalc_birthday_reminders"
    const val EXTRA_BIRTHDAY_ID = "birthday_id"
    const val EXTRA_NAME = "birthday_name"
    const val EXTRA_TURNING_AGE = "turning_age"
    const val EXTRA_DAYS_BEFORE = "days_before"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Birthday Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Offline local reminders for saved family and friends' birthdays"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun scheduleReminder(
        context: Context,
        birthday: SavedBirthdayEntity,
        leapDayConvention: LeapDayConvention
    ) {
        ensureNotificationChannel(context)
        if (!birthday.reminderEnabled) {
            cancelReminder(context, birthday.id)
            return
        }

        val dob = GregorianDate.parseIsoOrNull(birthday.dobIso) ?: return
        val today = GregorianDate.today()
        val (nextBday, turningAge) = AgeCalculators.findNextBirthday(dob, today, leapDayConvention)
        var triggerDate = nextBday.minusDays(birthday.reminderDaysBefore.toLong())
        if (triggerDate < today) {
            // Schedule for the following year's birthday if reminder window already passed
            val (followingBday, followingAge) = AgeCalculators.findNextBirthday(dob, nextBday, leapDayConvention)
            triggerDate = followingBday.minusDays(birthday.reminderDaysBefore.toLong())
            scheduleAtDate(context, birthday, triggerDate, followingAge)
            return
        }
        scheduleAtDate(context, birthday, triggerDate, turningAge)
    }

    private fun scheduleAtDate(
        context: Context,
        birthday: SavedBirthdayEntity,
        triggerDate: GregorianDate,
        turningAge: Int
    ) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, triggerDate.year)
            set(Calendar.MONTH, triggerDate.month - 1)
            set(Calendar.DAY_OF_MONTH, triggerDate.day)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val triggerMillis = maxOf(cal.timeInMillis, System.currentTimeMillis() + 60_000L)

        val intent = Intent(context, BirthdayReminderReceiver::class.java).apply {
            putExtra(EXTRA_BIRTHDAY_ID, birthday.id)
            putExtra(EXTRA_NAME, birthday.name)
            putExtra(EXTRA_TURNING_AGE, turningAge)
            putExtra(EXTRA_DAYS_BEFORE, birthday.reminderDaysBefore)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            birthday.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Play Policy compliant inexact allow-while-idle alarm (no SCHEDULE_EXACT_ALARM required)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
    }

    fun cancelReminder(context: Context, birthdayId: Long) {
        val intent = Intent(context, BirthdayReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            birthdayId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}

class BirthdayReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(BirthdayReminderScheduler.EXTRA_BIRTHDAY_ID, 0L)
        val name = intent.getStringExtra(BirthdayReminderScheduler.EXTRA_NAME) ?: return
        val turningAge = intent.getIntExtra(BirthdayReminderScheduler.EXTRA_TURNING_AGE, 0)
        val daysBefore = intent.getIntExtra(BirthdayReminderScheduler.EXTRA_DAYS_BEFORE, 0)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        BirthdayReminderScheduler.ensureNotificationChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            id.toInt(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (daysBefore == 0) {
            "Happy Birthday, $name!"
        } else {
            "Upcoming Birthday: $name"
        }
        val body = if (daysBefore == 0) {
            "$name turns $turningAge today."
        } else {
            "$name turns $turningAge in $daysBefore day(s)."
        }

        val notification = NotificationCompat.Builder(context, BirthdayReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(id.toInt(), notification)
    }
}
