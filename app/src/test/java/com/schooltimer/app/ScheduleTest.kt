package com.schooltimer.app

import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.*

class ScheduleTest {
    private val monday = LocalDate.of(2026, 12, 14)
    private val week = Schedule(schedule = mapOf("monday" to listOf("Math", null, " ", "Science")))

    private fun at(time: String, schedule: Schedule = week) =
        calculate(schedule, LocalTime.parse(time), monday)

    @Test
    fun fractionalSecondsDoNotEndEarly() {
        assertEquals(1L, at("08:29:59.999").remaining)
        assertEquals(1L, at("09:14:59.999").remaining)
        assertEquals(1L, at("11:24:59.999").remaining)
        assertEquals(1L, at("12:09:59.999").remaining)
    }

    @Test
    fun boundariesAndFreePeriods() {
        val first = at("08:30")
        assertEquals("Math", first.currentSubject)
        assertEquals("Science", first.nextSubject)
        assertEquals(2, first.total)
        assertEquals(2700L, first.remaining)
        assertEquals(0.5f, at("08:52:30").progress)
        val gap = at("09:15")
        assertEquals(SchoolState.BREAK, gap.state)
        assertEquals(1, gap.completed)
        assertEquals(0f, gap.progress)
        assertEquals(7800L, gap.remaining)
        assertEquals("Science", at("11:25").currentSubject)
        assertNull(at("11:25").next)
        assertEquals(TimeState(SchoolState.AFTER, completed = 2, total = 2), at("12:10"))
    }

    @Test
    fun daysAreIndependent() {
        val sunday = monday.minusDays(1)
        assertEquals(SchoolState.EMPTY, calculate(week, LocalTime.MAX, sunday).state)
        assertEquals(SchoolState.BEFORE, at("00:00").state)
        val weekend = Schedule(schedule = mapOf("sunday" to listOf(null, "Art")))
        assertEquals("Art", calculate(weekend, LocalTime.MIN, sunday).nextSubject)
        assertEquals(SchoolState.EMPTY, at("09:30", weekend).state)
    }

    @Test
    fun adjacentSlotsHaveNoPhantomBreak() {
        val schedule =
            Schedule(
                    lessonTimes =
                        listOf(LessonTime(1, "08:00", "09:00"), LessonTime(2, "09:00", "10:00")),
                    schedule = mapOf("monday" to listOf("A", "B")),
                )
                .checked()
        assertEquals("B", at("09:00", schedule).currentSubject)
    }

    @Test
    fun deletionKeepsSubjectsAlignedAcrossWeek() {
        val edited =
            week.copy(schedule = week.schedule + ("tuesday" to listOf("A", "B", "C"))).removeSlot(1)
        assertEquals(listOf("A", "C"), edited.schedule["tuesday"])
        assertEquals("Science", edited.lessons(0).last().subject)
        assertEquals(3, edited.lessons(0).last().slot.number)
        assertEquals("11:25", edited.lessons(0).last().slot.start)
        assertEquals(8, week.lessonTimes.size)
    }

    @Test
    fun addingSlotsDoesNotRepeatTimesOrWrap() {
        val times = defaultTimes()
        val ninth = nextSlot(times)
        assertEquals(LessonTime(9, "16:00", "16:45"), ninth)
        assertEquals("16:55", nextSlot(times + ninth).start)
        assertFailsWith<ScheduleError> { nextSlot(listOf(ninth.copy(end = "23:30"))) }
    }

    @Test
    fun legacyDefaultsAndUserTextRoundTrip() {
        val original =
            parseScheduleJson(
                """{"schoolName":"Школа","schedule":{"monday":["Мова",null]},"extra":1}"""
            )
        assertEquals("Мова", original.lessons(0).single().subject)
        assertEquals("Школа", original.schoolName)
        val exported = scheduleJson.encodeToString(original)
        assertTrue("lessonTimes" in exported)
        assertEquals(original, parseScheduleJson("\uFEFF" + exported))
        assertEquals(Schedule(), parseScheduleJson(scheduleJson.encodeToString(Schedule())))
    }

    @Test
    fun malformedOrIncompleteJsonNeverCreatesDemoData() {
        listOf(
                "",
                "null",
                "{",
                "{}",
                """{"schoolName":"test"}""",
                """{"schedule":{}}""",
                """{"schedule":{"mon":["A"]}}""",
                """{"schedule":{"monday":[]},"version":99}""",
                """{"schedule":{"monday":[]},"lessonTimes":[]}""",
            )
            .forEach { text -> assertFailsWith<ScheduleError> { parseScheduleJson(text) } }
    }

    @Test
    fun invalidRangesAndUnmappedSubjectsAreRejected() {
        for ((start, end) in
            listOf(
                "bad" to "09:00",
                "09:00" to "09:00",
                "09:00" to "08:00",
                "09:00" to "10:00",
                "08:00" to "24:00",
            )) {
            assertFailsWith<ScheduleError> {
                week
                    .copy(lessonTimes = listOf(LessonTime(1, start, end)) + defaultTimes().drop(1))
                    .checked()
            }
        }
        assertFailsWith<ScheduleError> { week.copy(lessonTimes = defaultTimes().take(2)).checked() }
    }

    @Test
    fun boundedFileRead() {
        assertEquals("Мова", readSchedule("Мова".byteInputStream()))
        assertFailsWith<ScheduleError> { readSchedule("x".repeat(1048577).byteInputStream()) }
    }

    @Test
    fun durations() {
        assertEquals("00:00", formatDuration(-1))
        assertEquals("00:09", formatDuration(9))
        assertEquals("1:00:01", formatDuration(3601))
    }

    @Test
    fun customNumbersAndEmptyPeriodsSurviveRoundTrip() {
        val custom =
            Schedule(
                lessonTimes =
                    listOf(LessonTime(0, "07:00", "07:40"), LessonTime(3, "09:00", "09:40")),
                schedule = mapOf("monday" to listOf(null, "Math")),
            )
        val restored = parseScheduleJson(scheduleJson.encodeToString(custom))
        assertEquals(custom, restored)
        assertEquals(3, restored.removeSlot(0).lessons(0).single().slot.number)
    }

    @Test
    fun invalidUtf8DoesNotSilentlyChangeSubjectNames() {
        assertFailsWith<java.nio.charset.MalformedInputException> {
            readSchedule(byteArrayOf(0xC3.toByte(), 0x28).inputStream())
        }
    }
}
