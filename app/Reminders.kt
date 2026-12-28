package com.example.kuliahmate

import android.app.*
import android.content.*
import android.os.Build
import org.json.JSONArray

object Reminders {
    private fun pending(c: Context, id: Long, extra: Intent.() -> Unit = {}): PendingIntent =
        PendingIntent.getBroadcast(c, id.toInt(),
            Intent(c, ClassReceiver::class.java).setAction("CLASS").apply(extra),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    fun scheduleClass(c: Context, x: ClassItem) {
        val time = Logic.nextClassReminder(x.day, x.start, System.currentTimeMillis()) ?: return
        val p = pending(c, x.id) {
            putExtra("id", x.id); putExtra("subject", x.subject); putExtra("day", x.day)
            putExtra("start", x.start); putExtra("room", x.room)
        }
        (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, p)
    }

    fun cancelClass(c: Context, id: Long) =
        (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending(c, id))
}

class ClassReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val x = ClassItem(i.getLongExtra("id", 0), i.getStringExtra("subject") ?: return,
            i.getStringExtra("day") ?: return, i.getStringExtra("start") ?: return, "",
            i.getStringExtra("room") ?: "")
        val m = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val b = if (Build.VERSION.SDK_INT >= 26) {
            m.createNotificationChannel(NotificationChannel("class_reminders", "Pengingat Kuliah",
                NotificationManager.IMPORTANCE_HIGH))
            Notification.Builder(c, "class_reminders")
        } else {
            @Suppress("DEPRECATION") Notification.Builder(c)
        }
        m.notify("class", x.id.toInt(), b.setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Kuliah: ${x.subject}")
            .setContentText("Mulai ${x.start} • ${x.room}").setAutoCancel(true).build())
        Reminders.scheduleClass(c, x) // jadwalkan minggu depan
    }
}

/** Alarm hilang saat HP restart, jadi dipasang ulang. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = c.getSharedPreferences("kuliahmate_data", Context.MODE_PRIVATE)
        val a = JSONArray(prefs.getString("classes", "[]"))
        for (n in 0 until a.length()) {
            val o = a.getJSONObject(n)
            Reminders.scheduleClass(c, ClassItem(o.getLong("id"), o.getString("subject"),
                o.getString("day"), o.getString("start"), o.getString("end"), o.getString("room")))
        }
        val t = JSONArray(prefs.getString("tasks", "[]"))
        val alarm = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (n in 0 until t.length()) {
            val o = t.getJSONObject(n)
            val time = o.getLong("deadline") - 3600000L
            if (o.optBoolean("done") || time <= System.currentTimeMillis()) continue
            val id = o.getLong("id").toInt()
            val intent = Intent(c, ReminderReceiver::class.java)
                .putExtra("title", o.getString("title")).putExtra("course", o.getString("course"))
                .putExtra("id", id)
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, PendingIntent.getBroadcast(c, id,
                intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        }
    }
}
