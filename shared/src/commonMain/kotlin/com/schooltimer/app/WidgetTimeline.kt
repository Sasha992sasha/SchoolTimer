package com.schooltimer.app

import kotlinx.datetime.*
import kotlinx.serialization.Serializable

@Serializable
internal data class WidgetPhase(val start: Long, val end: Long?, val subject: String)

internal fun widgetTimeline(schedule: Schedule, date: LocalDate, zone: TimeZone): List<WidgetPhase> =
    buildList {
        repeat(8) { offset ->
            val day = date.plus(offset, DateTimeUnit.DAY)
            val lessons = schedule.lessons(day.dayOfWeek.isoDayNumber - 1)
            var cursor = day.atStartOfDayIn(zone).epochSeconds
            fun epoch(second: Int) = day.atTime(LocalTime.fromSecondOfDay(second))
                .toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE).epochSeconds
            lessons.forEachIndexed { index, lesson ->
                val start = epoch(lesson.start)
                val end = epoch(lesson.end)
                if (start > cursor) add(WidgetPhase(cursor, start, if (index == 0) "Before school" else "Break"))
                if (end > start) add(WidgetPhase(start, end, lesson.subject))
                cursor = end
            }
            add(WidgetPhase(cursor, null, if (lessons.isEmpty()) "No lessons today" else "All done 🎉"))
        }
    }
