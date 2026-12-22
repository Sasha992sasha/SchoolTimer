package com.schooltimer.app

import com.schooltimer.app.resources.*
import kotlinx.datetime.*
import org.jetbrains.compose.resources.StringResource
import kotlinx.serialization.Required
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable data class LessonTime(val number: Int, val start: String, val end: String)

@Serializable
data class Schedule(
    val version: Int = 1,
    val schoolName: String = "",
    val lessonTimes: List<LessonTime> = defaultTimes(),
    @Required val schedule: Map<String, List<String?>> = dayKeys.associateWith { emptyList() },
)

fun defaultTimes() =
    listOf(
        LessonTime(1, "08:30", "09:15"),
        LessonTime(2, "09:25", "10:10"),
        LessonTime(3, "10:20", "11:05"),
        LessonTime(4, "11:25", "12:10"),
        LessonTime(5, "12:20", "13:05"),
        LessonTime(6, "13:15", "14:00"),
        LessonTime(7, "14:10", "14:55"),
        LessonTime(8, "15:05", "15:50"),
    )

val dayKeys = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
val accentColors =
    listOf(0xFF9CC2FF, 0xFFD0BCFF, 0xFF8BD8B2, 0xFFFFB77D, 0xFFFF9AA9, 0xFF7DE3F0, 0xFF5FE0D1)

enum class SchoolState {
    BEFORE,
    LESSON,
    BREAK,
    AFTER,
    EMPTY,
}

data class TimeState(
    val state: SchoolState,
    val current: LessonTime? = null,
    val currentSubject: String? = null,
    val next: LessonTime? = null,
    val nextSubject: String? = null,
    val remaining: Long = 0,
    val progress: Float = 0f,
    val completed: Int = 0,
    val total: Int = 0,
)

val scheduleJson = Json {
    encodeDefaults = true
    prettyPrint = true
    ignoreUnknownKeys = true
}

class ScheduleError(val label: StringResource, vararg val args: Int) : IllegalArgumentException()

fun parseScheduleJson(text: String): Schedule {
    val schedule =
        try {
            scheduleJson.decodeFromString<Schedule>(text.removePrefix("\uFEFF"))
        } catch (_: IllegalArgumentException) {
            throw ScheduleError(Res.string.invalid_json)
        }
    return schedule.checked()
}

private fun clockTime(text: String, number: Int): LocalTime {
    val time =
        try {
            LocalTime.parse(text)
        } catch (_: IllegalArgumentException) {
            throw ScheduleError(Res.string.invalid_time, number)
        }
    if (time.nanosecond != 0) throw ScheduleError(Res.string.invalid_time, number)
    return time
}

fun Schedule.checked(): Schedule {
    if (version !in 1..2) throw ScheduleError(Res.string.unsupported_version)
    if (lessonTimes.isEmpty()) throw ScheduleError(Res.string.no_slots)
    if (
        schedule.isEmpty() ||
            schedule.keys.any { it !in dayKeys } ||
            schedule.values.any { day -> day.drop(lessonTimes.size).any { !it.isNullOrBlank() } }
    )
        throw ScheduleError(Res.string.invalid_days)
    var previousEnd = LocalTime(0, 0)
    lessonTimes.forEachIndexed { index, lesson ->
        val number = lesson.number
        val start = clockTime(lesson.start, number)
        val end = clockTime(lesson.end, number)
        if (end <= start) throw ScheduleError(Res.string.invalid_end, number)
        if (start < previousEnd)
            throw ScheduleError(Res.string.overlap, lessonTimes[index - 1].number, number)
        previousEnd = end
    }
    return this
}

fun Schedule.removeSlot(index: Int): Schedule {
    require(lessonTimes.size > 1 && index in lessonTimes.indices)
    val sequential = lessonTimes.indices.all { lessonTimes[it].number == it + 1 }
    return copy(
        lessonTimes =
            lessonTimes
                .filterIndexed { i, _ -> i != index }
                .mapIndexed { i, t -> if (sequential) t.copy(number = i + 1) else t },
        schedule = schedule.mapValues { (_, day) -> day.filterIndexed { i, _ -> i != index } },
    )
}

fun nextSlot(times: List<LessonTime>): LessonTime {
    val number = times.last().number + 1
    val previous = clockTime(times.last().end, number - 1)
    val start = previous.toSecondOfDay() + 10 * 60
    val end = start + 45 * 60
    if (end >= 86_400) throw ScheduleError(Res.string.no_room)
    return LessonTime(number, LocalTime.fromSecondOfDay(start).toString(), LocalTime.fromSecondOfDay(end).toString())
}

fun formatDuration(seconds: Long): String {
    val s = seconds.coerceAtLeast(0)
    val minutes = (s / 60 % 60).toString().padStart(2, '0')
    val tail = "$minutes:${(s % 60).toString().padStart(2, '0')}"
    return if (s >= 3600) "${s / 3600}:$tail" else tail
}

data class Lesson(val slot: LessonTime, val subject: String) {
    val start = LocalTime.parse(slot.start).toSecondOfDay()
    val end = LocalTime.parse(slot.end).toSecondOfDay()
}

fun Schedule.lessons(day: Int): List<Lesson> {
    val subjects = schedule[dayKeys[day]].orEmpty()
    return lessonTimes.mapIndexedNotNull { index, slot ->
        subjects.getOrNull(index)?.takeIf { it.isNotBlank() }?.let { Lesson(slot, it) }
    }
}

fun calculate(schedule: Schedule, now: LocalTime, date: LocalDate): TimeState =
    calculate(schedule.lessons(date.dayOfWeek.isoDayNumber - 1), now)

fun calculate(lessons: List<Lesson>, now: LocalTime): TimeState {
    if (lessons.isEmpty()) return TimeState(SchoolState.EMPTY)
    // Use whole clock seconds so a running phase never displays 00:00.
    val second = now.toSecondOfDay()
    val index = lessons.indexOfFirst { second < it.end }
    if (index < 0)
        return TimeState(SchoolState.AFTER, completed = lessons.size, total = lessons.size)
    val lesson = lessons[index]
    val current = lesson.takeIf { second >= it.start }
    val next = if (current == null) lesson else lessons.getOrNull(index + 1)
    val start = current?.start ?: lessons.getOrNull(index - 1)?.end
    val end = current?.end ?: lesson.start
    return TimeState(
        state =
            when {
                current != null -> SchoolState.LESSON
                index == 0 -> SchoolState.BEFORE
                else -> SchoolState.BREAK
            },
        current = current?.slot,
        currentSubject = current?.subject,
        next = next?.slot,
        nextSubject = next?.subject,
        remaining = (end - second).toLong(),
        progress = if (start == null) 0f else (second - start).toFloat() / (end - start),
        completed = index,
        total = lessons.size,
    )
}
