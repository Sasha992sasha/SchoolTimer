package com.schooltimer.app

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri

private const val REPOSITORY_URL = "https://github.com/Sasha992sasha/SchoolTimer"

@Composable
fun SettingsScreen(vm: MainViewModel, schedule: Schedule) {
    var message by remember { mutableStateOf("") }
    val export = rememberExport(schedule) { message = it }
    LazyColumn(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 30.dp),
    ) {
        item {
            Text(stringResource(R.string.settings), fontSize = 30.sp, fontWeight = FontWeight.Bold)
        }
        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        stringResource(R.string.appearance),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.dark), Modifier.weight(1f))
                        Switch(vm.dark, { vm.toggleDark() })
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        stringResource(R.string.accent),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    if (supported) {
                        Row(
                            modifier =
                                Modifier.fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .toggleable(
                                        value = vm.useDeviceColors,
                                        role = Role.Checkbox,
                                        onValueChange = vm::updateDeviceColors,
                                    ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.use_device_colors), Modifier.weight(1f))
                            Checkbox(checked = vm.useDeviceColors, onCheckedChange = null)
                        }
                    }
                    if (!supported || !vm.useDeviceColors) {
                        AccentPalette(vm.accent, vm::updateAccent)
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text(
                        stringResource(R.string.schedule),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Button({ vm.editorDraft = schedule }, Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Edit, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.edit))
                    }
                    OutlinedButton({ vm.jsonDraft = "" }, Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.import_json))
                    }
                    OutlinedButton(
                        { export.launch("school-timer.json") },
                        Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.export_json))
                    }
                }
            }
        }
        if (message.isNotEmpty()) item { Text(message, color = MaterialTheme.colorScheme.primary) }
        item { SettingsFooter() }
    }
}

@Composable
private fun AccentPalette(selected: Int, onSelected: (Int) -> Unit) {
    Spacer(Modifier.height(12.dp))
    Row(
        Modifier.widthIn(max = 368.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        accentColors.forEachIndexed { i, c ->
            val description = stringResource(R.string.accent_description, i + 1)
            Box(
                Modifier.weight(1f)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(Color(c))
                    .clickable { onSelected(i) }
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                if (selected == i)
                    Icon(
                        Icons.Default.Check,
                        contentDescription =
                            stringResource(R.string.selected_accent),
                        tint = Color.Black,
                    )
            }
        }
    }
}

@Composable
private fun SettingsFooter() {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(R.string.app_version, BuildConfig.VERSION_NAME),
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FilledTonalButton(
            onClick = {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, REPOSITORY_URL.toUri()))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.no_browser, Toast.LENGTH_SHORT).show()
                }
            },
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(stringResource(R.string.github))
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Default.ArrowOutward, null, Modifier.size(18.dp))
        }
    }
}
