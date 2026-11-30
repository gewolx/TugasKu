package com.gewol.tugasku

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Logika penjadwalan notifikasi yang murni dan bisa diuji tanpa Android. */

object ReminderRequestCodes {
    const val SLOT_COUNT = 16
    const val SNOOZE_SLOT = 15
    val NORMAL_SLOTS: IntRange = 0 until SNOOZE_SLOT

    fun forTask(id: Long, slot: Int): Int = id.hashCode() * SLOT_COUNT + slot

    fun allSlots(): IntRange = 0..SNOOZE_SLOT
}

object DigestSchedulePolicy {
    const val REQUEST_CODE = 7001

    fun nextTrigger(
        minutesOfDay: Int,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val minute = minutesOfDay.coerceIn(0, 23 * 60 + 59)
        var trigger = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
            .atTime(minute / 60, minute % 60)
            .atZone(zone)
        if (trigger.toInstant().toEpochMilli() <= nowMillis) {
            trigger = trigger.plusDays(1)
        }
        return trigger.toInstant().toEpochMilli()
    }
}
