package com.schooltimer.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.schooltimer.app.resources.*
import kotlinx.coroutines.*

@Composable
internal actual fun rememberDocumentImport(
    busy: (Boolean) -> Unit,
    success: (String) -> Unit,
    failure: (ScheduleError) -> Unit,
): () -> Unit {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            busy(true)
            try {
                val text = withContext(Dispatchers.IO) {
                    readSchedule(requireNotNull(resolver.openInputStream(uri)))
                }
                success(text)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (problem: ScheduleError) {
                failure(problem)
            } catch (_: Exception) {
                failure(ScheduleError(Res.string.open_error))
            } finally {
                busy(false)
            }
        }
    }
    return { picker.launch(arrayOf("application/json", "text/plain")) }
}

@Composable
internal actual fun rememberDocumentExport(schedule: Schedule?, result: (Boolean) -> Unit): (String) -> Unit {
    val resolver = LocalContext.current.contentResolver
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && schedule != null) scope.launch {
            val saved = try {
                withContext(Dispatchers.IO) {
                    requireNotNull(resolver.openOutputStream(uri, "wt")).bufferedWriter().use {
                        it.write(scheduleJson.encodeToString(schedule))
                    }
                }
                true
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                false
            }
            result(saved)
        }
    }
    return { picker.launch(it) }
}
