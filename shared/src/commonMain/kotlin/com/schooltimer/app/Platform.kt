package com.schooltimer.app

import androidx.compose.runtime.Composable
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

internal expect val supportsDeviceColors: Boolean

@Composable
internal expect fun platformColors(dark: Boolean, accentColor: Color, useDeviceColors: Boolean): ColorScheme

@Composable
internal expect fun SystemBars(dark: Boolean)

@Composable
internal expect fun ObserveClockChanges(changed: () -> Unit)

@Composable
internal expect fun Notice(text: String, dismiss: () -> Unit)

@Composable
internal expect fun rememberOpenLink(failed: () -> Unit): (String) -> Unit

@Composable
internal expect fun rememberDocumentImport(
    busy: (Boolean) -> Unit,
    success: (String) -> Unit,
    failure: (ScheduleError) -> Unit,
): () -> Unit

@Composable
internal expect fun rememberDocumentExport(schedule: Schedule?, result: (Boolean) -> Unit): (String) -> Unit
