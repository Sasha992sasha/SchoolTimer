package com.schooltimer.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

private val dateFormat = DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)
val weekdays =
    DayOfWeek.entries.map { it.getDisplayName(java.time.format.TextStyle.FULL, Locale.ENGLISH) }

@Composable
fun currentClock(schedule: Schedule? = null): LocalDateTime {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current
    var clock by remember { mutableStateOf(LocalDateTime.now()) }
    var revision by remember { mutableIntStateOf(0) }
    DisposableEffect(context) {
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    revision++
                }
            }
        val changes =
            IntentFilter(Intent.ACTION_TIME_CHANGED).apply {
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_DATE_CHANGED)
            }
        ContextCompat.registerReceiver(
            context,
            receiver,
            changes,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose { context.unregisterReceiver(receiver) }
    }
    LaunchedEffect(lifecycle, schedule, revision) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = ZonedDateTime.now()
                val date = now.toLocalDate()
                val end = schedule?.lessons(date.dayOfWeek.value - 1)?.lastOrNull()?.end
                do {
                    val tick = ZonedDateTime.now()
                    if (tick.toLocalDate() != date) break
                    clock = tick.toLocalDateTime()
                    if (end == null || tick.toLocalTime().toSecondOfDay() >= end) {
                        val midnight = date.plusDays(1).atStartOfDay(tick.zone)
                        delay(Duration.between(tick, midnight).toMillis().coerceAtLeast(1))
                        break
                    }
                    delay(1000L - tick.nano / 1_000_000)
                } while (true)
            }
        }
    }
    return clock
}

@Composable
fun HomeScreen(schedule: Schedule, modifier: Modifier = Modifier) {
    val clock = currentClock(schedule)
    val date = clock.toLocalDate()
    val day = date.dayOfWeek.value - 1
    val todayLessons = remember(schedule, day) { schedule.lessons(day) }
    val state = calculate(todayLessons, clock.toLocalTime())
    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp),
    ) {
        item {
            Text(weekdays[day], fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text(date.format(dateFormat), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            AnimatedContent(state, contentKey = { it.state }, label = "state") { phase ->
                when (phase.state) {
                    SchoolState.LESSON ->
                        InfoCard(
                            stringResource(R.string.now),
                            phase.currentSubject ?: ("-"),
                            stringResource(R.string.lesson_end),
                            formatDuration(phase.remaining),
                            phase.progress,
                            stringResource(R.string.next_subject, phase.nextSubject ?: "—"),
                        )
                    SchoolState.BREAK ->
                        InfoCard(
                            stringResource(R.string.break_label),
                            stringResource(R.string.relax),
                            stringResource(R.string.next_in),
                            formatDuration(phase.remaining),
                            phase.progress,
                            phase.nextSubject ?: "-",
                        )
                    SchoolState.BEFORE ->
                        InfoCard(
                            stringResource(R.string.today_label),
                            stringResource(R.string.before),
                            stringResource(R.string.first_in),
                            formatDuration(phase.remaining),
                            0f,
                            phase.nextSubject ?: "-",
                        )
                    SchoolState.AFTER ->
                        InfoCard(
                            stringResource(R.string.done),
                            stringResource(R.string.finished),
                            "",
                            "",
                            1f,
                            null,
                        )
                    SchoolState.EMPTY ->
                        InfoCard(
                            stringResource(R.string.today_label),
                            stringResource(R.string.empty),
                            "",
                            "",
                            1f,
                            null,
                        )
                }
            }
        }
        if (state.next != null)
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors =
                        CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text(
                            stringResource(R.string.next),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            state.nextSubject ?: "-",
                            fontSize = 24.sp,
                            lineHeight = 29.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "${state.next.start} - ${state.next.end}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.today),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${state.completed}/${state.total}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (todayLessons.isEmpty()) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.empty_day),
                        Modifier.padding(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(todayLessons) { (t, s) ->
                ListItem(
                    leadingContent = { Text("${t.number}", fontWeight = FontWeight.Bold) },
                    headlineContent = { Text(s) },
                    supportingContent = { Text("${t.start} – ${t.end}") },
                )
            }
        }
    }
}

@Composable
fun InfoCard(
    title: String,
    subject: String,
    caption: String,
    value: String,
    progress: Float,
    next: String?,
) {
    Card(shape = RoundedCornerShape(30.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(6.dp))
            Text(subject, fontSize = 30.sp, lineHeight = 35.sp, fontWeight = FontWeight.Bold)
            if (caption.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (value.isNotEmpty()) {
                Text(value, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                )
            }
            if (next != null) {
                Spacer(Modifier.height(10.dp))
                Text(next, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun ScheduleScreen(schedule: Schedule, date: LocalDate) {
    var selected by rememberSaveable(date) { mutableIntStateOf(date.dayOfWeek.value - 1) }
    val names = weekdays.map { it.take(3) }
    val lessons = remember(schedule, selected) { schedule.lessons(selected) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(stringResource(R.string.schedule), fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        LazyRow(
            state =
                rememberLazyListState(
                    initialFirstVisibleItemIndex = (selected - 4).coerceAtLeast(0)
                ),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            items(names.size) { index ->
                FilterChip(
                    selected = selected == index,
                    onClick = { selected = index },
                    label = { Text(names[index]) },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (lessons.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.empty_day),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            } else {
                items(lessons) { (lesson, subject) ->
                    ElevatedCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ListItem(
                            leadingContent = {
                                Text(
                                    "${lesson.number}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                )
                            },
                            headlineContent = { Text(subject, fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text("${lesson.start} – ${lesson.end}") },
                        )
                    }
                }
            }
        }
    }
}
