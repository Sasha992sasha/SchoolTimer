package com.schooltimer.app

import android.content.res.Resources
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.io.InputStream
import java.io.InputStreamReader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_CHARS = 1_048_576

fun ScheduleError.describe(resources: Resources) = resources.getString(label, *args.toTypedArray())

fun readSchedule(input: InputStream): String =
    InputStreamReader(input, Charsets.UTF_8.newDecoder()).buffered().use { reader ->
        val text = StringBuilder()
        val buffer = CharArray(8192)
        while (true) {
            val count = reader.read(buffer)
            if (count < 0) break
            if (text.length + count > MAX_CHARS) throw ScheduleError(R.string.too_large)
            text.append(buffer, 0, count)
        }
        text.toString()
    }

@Composable
fun rememberExport(
    schedule: Schedule?,
    result: (String) -> Unit,
): androidx.activity.compose.ManagedActivityResultLauncher<String, android.net.Uri?> {
    val resolver = LocalContext.current.contentResolver
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    return rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null && schedule != null)
            scope.launch {
                val message =
                    try {
                        withContext(Dispatchers.IO) {
                            val text = scheduleJson.encodeToString(schedule)
                            requireNotNull(resolver.openOutputStream(uri, "wt"))
                                .bufferedWriter()
                                .use { it.write(text) }
                        }
                        R.string.exported
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (_: Exception) {
                        R.string.export_error
                    }
                result(resources.getString(message))
            }
    }
}

@Composable
fun ScheduleJsonDialog(text: String, vm: MainViewModel, isTemporary: Boolean) {
    val resolver = LocalContext.current.contentResolver
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val enabled = !busy && !vm.saving
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null)
                scope.launch {
                    busy = true
                    try {
                        vm.jsonDraft =
                            withContext(Dispatchers.IO) {
                                readSchedule(
                                    requireNotNull(resolver.openInputStream(uri))
                                )
                            }
                        error = ""
                    } catch (cancel: CancellationException) {
                        throw cancel
                    } catch (problem: ScheduleError) {
                        error = problem.describe(resources)
                    } catch (_: Exception) {
                        error = resources.getString(R.string.open_error)
                    } finally {
                        busy = false
                    }
                }
        }
    AlertDialog(
        onDismissRequest = vm::closeDialog,
        title = { Text(stringResource(R.string.json_title)) },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedButton(
                    { picker.launch(arrayOf("application/json", "text/plain")) },
                    Modifier.fillMaxWidth(),
                    enabled = enabled,
                ) {
                    Icon(Icons.Default.FileOpen, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.open))
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    text,
                    {
                        if (it.length > MAX_CHARS) error = resources.getString(R.string.too_large)
                        else {
                            vm.jsonDraft = it
                            error = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(240.dp),
                    enabled = enabled,
                    placeholder = { Text(stringResource(R.string.paste)) },
                    isError = error.isNotEmpty(),
                    supportingText = { if (error.isNotEmpty()) Text(error) },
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
                            error = problem.describe(resources)
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = enabled,
            ) {
                Text(stringResource(R.string.import_action))
            }
        },
        dismissButton = {
            TextButton(vm::closeDialog, enabled = !vm.saving) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
