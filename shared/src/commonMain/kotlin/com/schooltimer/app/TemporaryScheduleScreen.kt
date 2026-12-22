package com.schooltimer.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.schooltimer.app.resources.*
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TemporaryScheduleScreen(vm: MainViewModel, temporary: Schedule?) {
    var showActions by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val export = rememberExport(temporary) { message = it }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
            Text(stringResource(Res.string.temporary), fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Button({ showActions = true }, Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Edit, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.change))
            }
        }
        if (message.isNotEmpty()) {
            Text(
                message,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
            )
        }
        if (temporary == null) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.EventNote,
                    null,
                    Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(Res.string.no_temp),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(Res.string.temp_intro),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            HomeScreen(temporary, Modifier.weight(1f))
        }
    }

    if (showActions) {
        AlertDialog(
            onDismissRequest = { showActions = false },
            title = { Text(stringResource(Res.string.change)) },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        {
                            showActions = false
                            vm.editorDraft = temporary ?: Schedule()
                        },
                        Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Edit, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.manual))
                    }
                    OutlinedButton(
                        {
                            showActions = false
                            vm.jsonDraft =
                                temporary?.let { scheduleJson.encodeToString(it) }.orEmpty()
                        },
                        Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.Code, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.edit_json))
                    }
                    OutlinedButton(
                        {
                            showActions = false
                            vm.jsonDraft = ""
                        },
                        Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Default.FileOpen, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.import_json))
                    }
                    if (temporary != null) {
                        OutlinedButton(
                            {
                                showActions = false
                                export("temporary-school-timer.json")
                            },
                            Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.FileDownload, null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(Res.string.export_json))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton({ showActions = false }) { Text(stringResource(Res.string.close)) }
            },
        )
    }
}
