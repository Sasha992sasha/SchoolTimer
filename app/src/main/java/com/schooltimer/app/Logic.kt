package com.schooltimer.app

import kotlinx.serialization.Serializable
import java.time.*
import kotlin.math.max

@Serializable
data class LessonTime(val number: Int, val start: String, val end: String)

@Serializable
data class Schedule(
    val version: Int = 1,
    val schoolName: String = "",
    val lessonTimes: List<LessonTime> = defaultTimes(),
    val schedule: Map<String, List<String?>> = defaultSchedule(),
)

fun defaultTimes() = listOf(
    LessonTime(1,"08:30","09:15"), LessonTime(2,"09:25","10:10"),
    LessonTime(3,"10:20","11:05"), LessonTime(4,"11:25","12:10"),
    LessonTime(5,"12:20","13:05"), LessonTime(6,"13:15","14:00"),
    LessonTime(7,"14:10","14:55"), LessonTime(8,"15:05","15:50")
)

fun defaultSchedule() = mapOf(
    "monday" to listOf("Математика","Українська мова","Фізика","Історія України","Інформатика","Англійська мова"),
    "tuesday" to listOf("Біологія","Математика","Географія","Фізика","Українська література"),
    "wednesday" to listOf("Математика","Українська мова","Фізика","Історія України","Інформатика"),
    "thursday" to listOf("Англійська мова","Математика","Біологія","Географія","Фізика"),
    "friday" to listOf("Українська мова","Математика","Історія України","Інформатика","Фізична культура"),
    "saturday" to emptyList(), "sunday" to emptyList()
)

val dayKeys = listOf("monday","tuesday","wednesday","thursday","friday","saturday","sunday")
val dayUk = listOf("Понеділок","Вівторок","Середа","Четвер","П'ятниця","Субота","Неділя")

val accentColors = listOf(
    0xFF9CC2FF, 0xFFD0BCFF, 0xFF8BD8B2,
    0xFFFFB77D, 0xFFFF9AA9, 0xFF7DE3F0, 0xFF5FE0D1
)

enum class SchoolState { BEFORE, LESSON, BREAK, AFTER, EMPTY }

data class TimeState(
    val state: SchoolState,
    val current: LessonTime? = null,
    val currentSubject: String? = null,
    val next: LessonTime? = null,
    val nextSubject: String? = null,
    val remaining: Long = 0,
    val progress: Float = 0f,
    val completed: Int = 0,
    val total: Int = 0
)

fun parseTime(s: String): LocalTime = runCatching { LocalTime.parse(s) }.getOrDefault(LocalTime.MIN)
fun secondsBetween(a: LocalTime, b: LocalTime): Long = Duration.between(a, b).seconds

fun validateSchedule(schedule: Schedule): String? {
    if (schedule.lessonTimes.isEmpty()) return "Розклад має містити хоча б один урок"

    var previousEnd: LocalTime? = null
    schedule.lessonTimes.forEachIndexed { index, lesson ->
        val start = runCatching { LocalTime.parse(lesson.start) }.getOrNull()
            ?: return "Урок ${index + 1}: неправильний час початку"
        val end = runCatching { LocalTime.parse(lesson.end) }.getOrNull()
            ?: return "Урок ${index + 1}: неправильний час кінця"
        if (!end.isAfter(start)) return "Урок ${index + 1}: кінець має бути після початку"
        if (previousEnd != null && !start.isAfter(previousEnd)) {
            return "Уроки ${index} і ${index + 1} перетинаються"
        }
        previousEnd = end
    }
    return null
}

fun formatDuration(seconds: Long): String {
    val s = max(0, seconds)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

fun calculate(schedule: Schedule, now: LocalTime, date: LocalDate): TimeState {
    val dayKey = dayKeys[date.dayOfWeek.value - 1]
    val subjects = schedule.schedule[dayKey].orEmpty()
    val entries = schedule.lessonTimes.mapIndexed { i, t -> t to subjects.getOrNull(i) }
        .filter { !it.second.isNullOrBlank() }

    if (entries.isEmpty()) return TimeState(SchoolState.EMPTY)

    val first = entries.first()
    val firstStart = parseTime(first.first.start)
    if (now < firstStart) {
        return TimeState(
            state = SchoolState.BEFORE,
            next = first.first,
            nextSubject = first.second,
            remaining = max(0, secondsBetween(now, firstStart)),
            total = entries.size
        )
    }

    entries.forEachIndexed { i, pair ->
        val t = pair.first
        val subject = pair.second
        val start = parseTime(t.start)
        val end = parseTime(t.end)

        if (now >= start && now < end) {
            val next = entries.getOrNull(i + 1)
            val totalSec = max(1, secondsBetween(start, end))
            return TimeState(
                state = SchoolState.LESSON,
                current = t,
                currentSubject = subject,
                next = next?.first,
                nextSubject = next?.second,
                remaining = max(0, secondsBetween(now, end)),
                progress = (secondsBetween(start, now).toFloat() / totalSec).coerceIn(0f, 1f),
                completed = i,
                total = entries.size
            )
        }

        val next = entries.getOrNull(i + 1)
        if (now >= end && next != null) {
            val nextStart = parseTime(next.first.start)
            if (now < nextStart) {
                val totalSec = max(1, secondsBetween(end, nextStart))
                return TimeState(
                    state = SchoolState.BREAK,
                    next = next.first,
                    nextSubject = next.second,
                    remaining = max(0, secondsBetween(now, nextStart)),
                    progress = (secondsBetween(end, now).toFloat() / totalSec).coerceIn(0f, 1f),
                    completed = i + 1,
                    total = entries.size
                )
            }
        }
    }

    return TimeState(
        state = SchoolState.AFTER,
        completed = entries.size,
        total = entries.size
    )
}
