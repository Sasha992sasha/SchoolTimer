package com.schooltimer.app

import kotlin.test.*
import kotlin.time.Instant
import kotlinx.datetime.*

class ClockTest {
    private val monday = LocalDate(2026, 12, 14)
    private val week = Schedule(schedule = mapOf("monday" to listOf("Math", null, "Physics")))

    @Test
    fun sameInstantCanCrossDayBoundary() {
        val time = Instant.parse("2026-12-14T06:30:00Z")
        fun state(id: String): SchoolState {
            val local = localNow(time, TimeZoneContext.System.get(id))
            return calculate(week, local.time, local.date).state
        }
        assertEquals(SchoolState.EMPTY, state("America/Los_Angeles"))
        assertEquals(SchoolState.BEFORE, state("UTC"))
        assertEquals(SchoolState.LESSON, state("Europe/Kyiv"))
    }

    @Test
    fun alignToSecondsAndCalendarMidnight() {
        val zone = TimeZoneContext.System.get("Europe/Berlin")
        val spring = LocalDate(2026, 3, 29).atStartOfDayIn(zone)
        val autumn = LocalDate(2026, 10, 25).atStartOfDayIn(zone)
        assertEquals(23 * 3600000L, nextTick(spring, zone, null))
        assertEquals(25 * 3600000L, nextTick(autumn, zone, null))
        val now = Instant.parse("2026-12-14T08:30:00.999Z")
        assertEquals(1L, nextTick(now, TimeZone.UTC, 40000))
        assertEquals(1L, nextTick(Instant.parse("2026-12-14T23:59:59.999Z"), TimeZone.UTC, 0))
    }

    @Test
    fun widgetAndTimerAgreeThroughoutTheDay() {
        val zone = TimeZone.UTC
        val timeline = widgetTimeline(week, monday, zone)
        val start = monday.atStartOfDayIn(zone).epochSeconds
        val lessons = week.lessons(0)
        var index = 0
        for (seconds in 0 until 86400) {
            val now = start + seconds
            if (timeline[index + 1].start <= now) index++
            val phase = timeline[index]
            val state = calculate(lessons, LocalTime.fromSecondOfDay(seconds))
            val title = when (state.state) {
                SchoolState.BEFORE -> "Before school"
                SchoolState.LESSON -> state.currentSubject
                SchoolState.BREAK -> "Break"
                SchoolState.AFTER -> "All done 🎉"
                SchoolState.EMPTY -> "No lessons today"
            }
            assertEquals(title, phase.subject)
            assertEquals(state.remaining, phase.end?.minus(now) ?: 0L)
        }
        assertEquals("No lessons today", timeline[index + 1].subject)
    }

    @Test
    fun legacyTimesKeepSecondsAndRejectFractions() {
        val late = listOf(LessonTime(3, "21:00", "22:00:15"))
        assertEquals(LessonTime(4, "22:10:15", "22:55:15"), nextSlot(late))
        assertFailsWith<ScheduleError> { nextSlot(listOf(late.single().copy(end = "22:00:00.1"))) }
        assertFailsWith<ScheduleError> { nextSlot(listOf(late.single().copy(end = "23:05"))) }
    }
}
