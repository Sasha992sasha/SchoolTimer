package com.schooltimer.app

import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.*

internal const val MAX_CHARS = 1_048_576

internal fun localNow(instant: Instant = Clock.System.now(), zone: TimeZone = TimeZoneContext.System.currentTimeZone()) =
    instant.toLocalDateTime(zone)

internal fun nextTick(instant: Instant, zone: TimeZone, lastEnd: Int?): Long {
    val local = localNow(instant, zone)
    if (lastEnd != null && local.time.toSecondOfDay() < lastEnd)
        return 1000L - instant.nanosecondsOfSecond / 1_000_000
    val midnight = local.date.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone)
    return (midnight - instant).inWholeMilliseconds.coerceAtLeast(1)
}
