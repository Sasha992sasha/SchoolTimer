package com.schooltimer.app

import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZoneContext

@Composable
internal fun WidgetUpdates(schedule: Schedule?, publish: (String) -> Unit) {
    if (schedule == null) return
    var revision by remember { mutableIntStateOf(0) }
    ObserveClockChanges { revision++ }
    LaunchedEffect(schedule, revision) {
        val zone = TimeZoneContext.System.currentTimeZone()
        val json = withContext(Dispatchers.Default) {
            scheduleJson.encodeToString(widgetTimeline(schedule, localNow(zone = zone).date, zone))
        }
        publish(json)
    }
}
