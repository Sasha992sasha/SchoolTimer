package com.schooltimer.app

import android.app.Activity
import android.content.*
import android.os.Build
import android.widget.Toast
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.WindowCompat

internal actual val supportsDeviceColors = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@Composable
internal actual fun platformColors(dark: Boolean, accentColor: Color, useDeviceColors: Boolean): ColorScheme =
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                val device = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                if (useDeviceColors) device else device.copy(primary = accentColor)
            }
            dark -> darkColorScheme(primary = accentColor)
            else -> lightColorScheme(primary = accentColor)
        }

@Composable
internal actual fun SystemBars(dark: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
}

@Composable
internal actual fun ObserveClockChanges(changed: () -> Unit) {
    val context = LocalContext.current
    val notify by rememberUpdatedState(changed)
    DisposableEffect(context) {
        val receiver =
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    notify()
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
}

@Composable
internal actual fun Notice(text: String, dismiss: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(text) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
        dismiss()
    }
}

@Composable
internal actual fun rememberOpenLink(failed: () -> Unit): (String) -> Unit {
    val context = LocalContext.current
    return { link ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri()))
        } catch (_: ActivityNotFoundException) {
            failed()
        }
    }
}
