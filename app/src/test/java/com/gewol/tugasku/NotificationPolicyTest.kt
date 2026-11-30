package com.gewol.tugasku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class NotificationPolicyTest {

    @Test
    fun requestCodeSeparatesTaskSlots() {
        val id = 42L
        val normal = ReminderRequestCodes.forTask(id, 0)
        assertEquals(normal + 1, ReminderRequestCodes.forTask(id, 1))
        assertEquals(normal + ReminderRequestCodes.SNOOZE_SLOT, ReminderRequestCodes.forTask(id, ReminderRequestCodes.SNOOZE_SLOT))
        assertNotEquals(normal, ReminderRequestCodes.forTask(43L, 0))
        assertEquals(0, ReminderRequestCodes.NORMAL_SLOTS.first)
        assertEquals(14, ReminderRequestCodes.NORMAL_SLOTS.last)
    }

    @Test
    fun digestMovesToNextDayWhenTimeHasPassed() {
        val now = Instant.parse("2026-11-27T10:00:00Z").toEpochMilli()
        val beforeNow = Instant.parse("2026-11-28T08:00:00Z").toEpochMilli()
        val exactlyNow = Instant.parse("2026-11-28T10:00:00Z").toEpochMilli()
        assertEquals(beforeNow, DigestSchedulePolicy.nextTrigger(8 * 60, now, ZoneOffset.UTC))
        assertEquals(exactlyNow, DigestSchedulePolicy.nextTrigger(10 * 60, now, ZoneOffset.UTC))
    }

    @Test
    fun digestKeepsFutureTimeToday() {
        val now = Instant.parse("2026-11-27T10:00:00Z").toEpochMilli()
        val expected = Instant.parse("2026-11-27T11:00:00Z").toEpochMilli()
        assertEquals(expected, DigestSchedulePolicy.nextTrigger(11 * 60, now, ZoneOffset.UTC))
    }

    @Test
    fun digestClampsInvalidMinute() {
        val now = Instant.parse("2026-11-27T10:00:00Z").toEpochMilli()
        val expected = Instant.parse("2026-11-27T23:59:00Z").toEpochMilli()
        assertEquals(expected, DigestSchedulePolicy.nextTrigger(5_000, now, ZoneOffset.UTC))
    }
}
