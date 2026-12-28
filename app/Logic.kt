package com.example.kuliahmate

import java.util.*

object Logic {
    val days = listOf("Senin","Selasa","Rabu","Kamis","Jumat","Sabtu","Minggu")

    /** Waktu pengingat kelas berikutnya (30 menit sebelum mulai), selalu di masa depan. */
    fun nextClassReminder(day: String, start: String, now: Long): Long? {
        val d = days.indexOf(day)
        val p = start.split(":").mapNotNull { it.trim().toIntOrNull() }
        if (d < 0 || p.size != 2 || p[0] !in 0..23 || p[1] !in 0..59) return null
        val c = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, p[0]); set(Calendar.MINUTE, p[1])
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            val today = (get(Calendar.DAY_OF_WEEK) + 5) % 7
            add(Calendar.DAY_OF_MONTH, (d - today + 7) % 7)
            add(Calendar.MINUTE, -30)
        }
        while (c.timeInMillis <= now) c.add(Calendar.DAY_OF_MONTH, 7)
        return c.timeInMillis
    }

    fun matches(title: String, course: String, done: Boolean, deadline: Long,
                query: String, filter: Int, now: Long): Boolean {
        val q = query.trim()
        if (!title.contains(q, true) && !course.contains(q, true)) return false
        return when (filter) {
            1 -> !done
            2 -> done
            3 -> !done && deadline < now
            else -> true
        }
    }

    fun percent(done: Int, total: Int) = if (total == 0) 0 else done * 100 / total
}
