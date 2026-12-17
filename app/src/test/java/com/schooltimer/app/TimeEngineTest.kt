package com.schooltimer.app

import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class TimeEngineTest {
    private val date = LocalDate.of(2026, 9, 2) // Wednesday
    private val schedule =
        Schedule(
            lessonTimes =
                listOf(
                    LessonTime(1, "08:30", "09:15"),
                    LessonTime(2, "09:25", "10:10"),
                    LessonTime(3, "10:30", "11:15"),
                ),
            schedule = mapOf("wednesday" to listOf("Math", "Physics", "History")),
        )

    @Test
    fun beforeFirstLesson() {
        assertEquals(SchoolState.BEFORE, calculate(schedule, LocalTime.of(8, 0), date).state)
    }

    @Test
    fun duringLesson() {
        val state = calculate(schedule, LocalTime.of(8, 45), date)
        assertEquals(SchoolState.LESSON, state.state)
        assertEquals("Math", state.currentSubject)
    }

    @Test
    fun duringBreak() {
        val state = calculate(schedule, LocalTime.of(9, 20), date)
        assertEquals(SchoolState.BREAK, state.state)
        assertEquals("Physics", state.nextSubject)
    }

    @Test
    fun afterLastLesson() {
        assertEquals(SchoolState.AFTER, calculate(schedule, LocalTime.of(12, 0), date).state)
    }

    @Test
    fun emptyDay() {
        val empty = schedule.copy(schedule = mapOf("wednesday" to emptyList()))
        assertEquals(SchoolState.EMPTY, calculate(empty, LocalTime.NOON, date).state)
    }
}
