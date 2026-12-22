package com.schooltimer.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.schooltimer.app.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ScheduleError.describe() = stringResource(label, *args.toTypedArray())

@Composable
internal fun rememberExport(schedule: Schedule?, result: (String) -> Unit): (String) -> Unit {
    val ok = stringResource(Res.string.exported)
    val failed = stringResource(Res.string.export_error)
    return rememberDocumentExport(schedule) { result(if (it) ok else failed) }
}

@Composable
fun ScheduleJsonDialog(text: String, vm: MainViewModel, isTemporary: Boolean) {
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<ScheduleError?>(null) }
    var busy by remember { mutableStateOf(false) }
    val enabled = !busy && !vm.saving
    val picker = rememberDocumentImport(
        busy = { busy = it },
        success = {
            vm.jsonDraft = it
            error = null
        },
        failure = { error = it },
    )
    AlertDialog(
        onDismissRequest = vm::closeDialog,
        title = { Text(stringResource(Res.string.json_title)) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedButton(
                    { picker() },
                    Modifier.fillMaxWidth(),
                    enabled = enabled,
                ) {
                    Icon(Icons.Default.FileOpen, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.open))
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    text,
                    {
                        if (it.length > MAX_CHARS) error = ScheduleError(Res.string.too_large)
                        else {
                            vm.jsonDraft = it
                            error = null
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                    enabled = enabled,
                    placeholder = { Text(stringResource(Res.string.paste)) },
                    isError = error != null,
                    supportingText = { error?.let { Text(it.describe()) } },
                )
            }
        },
        confirmButton = {
            Button(
                {
                    scope.launch {
                        busy = true
                        try {
                            val schedule =
                                withContext(Dispatchers.Default) { parseScheduleJson(text) }
                            vm.save(schedule, isTemporary)
                        } catch (problem: ScheduleError) {
                            error = problem
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = enabled,
            ) {
                Text(stringResource(Res.string.import_action))
            }
        },
        dismissButton = {
            TextButton(vm::closeDialog, enabled = !vm.saving) {
                Text(stringResource(Res.string.cancel))
            }
        },
    )
}
