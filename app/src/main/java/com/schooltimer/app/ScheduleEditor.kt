package com.schooltimer.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun ScheduleEditor(draft: Schedule, vm: MainViewModel, isTemporary: Boolean) {
    val resources = LocalResources.current
    var day by rememberSaveable { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    val times = draft.lessonTimes
    val days = draft.schedule

    fun updateSubject(index: Int, value: String) {
        val key = dayKeys[day]
        val list = days[key].orEmpty().toMutableList()
        while (list.size <= index) list.add("")
        list[index] = value
        vm.editorDraft = draft.copy(schedule = days + (key to list))
    }

    fun updateTime(index: Int, slot: LessonTime) {
        vm.editorDraft = draft.copy(lessonTimes = times.toMutableList().also { it[index] = slot })
        error = null
    }

    AlertDialog(
        onDismissRequest = vm::closeDialog,
        title = {
            Column {
                Text(stringResource(R.string.editor))
                error?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        text = {
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 620.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    OutlinedTextField(
                        draft.schoolName,
                        { vm.editorDraft = draft.copy(schoolName = it) },
                        label = { Text(stringResource(R.string.school)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                }
                item {
                    Text(
                        stringResource(R.string.day),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        weekdays.forEachIndexed { i, name ->
                            FilterChip(
                                selected = day == i,
                                onClick = { day = i },
                                label = { Text(name.take(3)) },
                            )
                        }
                    }
                }
                items(times.size) { i ->
                    val lesson = times[i]
                    val subject = days[dayKeys[day]].orEmpty().getOrNull(i).orEmpty()
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    stringResource(R.string.lesson_number, lesson.number),
                                    modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.Bold,
                                )
                                IconButton(
                                    {
                                        vm.editorDraft = draft.removeSlot(i)
                                        error = null
                                    },
                                    enabled = times.size > 1,
                                ) {
                                    Icon(Icons.Default.Delete, stringResource(R.string.delete))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    lesson.start,
                                    { value -> updateTime(i, lesson.copy(start = value)) },
                                    label = { Text(stringResource(R.string.start)) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions =
                                        KeyboardOptions(keyboardType = KeyboardType.Ascii),
                                )
                                OutlinedTextField(
                                    lesson.end,
                                    { value -> updateTime(i, lesson.copy(end = value)) },
                                    label = { Text(stringResource(R.string.end)) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions =
                                        KeyboardOptions(keyboardType = KeyboardType.Ascii),
                                )
                            }
                            OutlinedTextField(
                                subject,
                                { updateSubject(i, it) },
                                label = { Text(stringResource(R.string.subject)) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                        }
                    }
                }

                item {
                    OutlinedButton(
                        {
                            try {
                                vm.editorDraft = draft.copy(lessonTimes = times + nextSlot(times))
                                error = null
                            } catch (problem: ScheduleError) {
                                error = problem.describe(resources)
                            }
                        },
                        Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.add))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                {
                    try {
                        vm.save(draft.copy(version = 2).checked(), isTemporary)
                    } catch (problem: ScheduleError) {
                        error = problem.describe(resources)
                    }
                },
                enabled = !vm.saving,
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(vm::closeDialog, enabled = !vm.saving) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
