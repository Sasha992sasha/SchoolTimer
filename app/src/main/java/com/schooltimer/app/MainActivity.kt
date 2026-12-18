package com.schooltimer.app

import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun SchoolTimerTheme(
    dark: Boolean,
    accent: Int,
    useDeviceColors: Boolean,
    content: @Composable () -> Unit,
) {
    val accentColor = Color(accentColors[accent.coerceIn(0, accentColors.lastIndex)])
    val colors =
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val context = LocalContext.current
                val device = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                if (useDeviceColors) device else device.copy(primary = accentColor)
            }
            dark -> darkColorScheme(primary = accentColor)
            else -> lightColorScheme(primary = accentColor)
        }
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
    MaterialTheme(colorScheme = colors, content = content)
}

@Composable
fun MainApp(vm: MainViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    if (!vm.ready) return
    val schedule = vm.schedule
    val context = LocalContext.current
    LaunchedEffect(vm.error) {
        if (vm.error != 0) {
            android.widget.Toast.makeText(context, vm.error, android.widget.Toast.LENGTH_LONG)
                .show()
            vm.dismissError()
        }
    }
    SchoolTimerTheme(vm.dark, vm.accent, vm.useDeviceColors) {
        vm.editorDraft?.let { ScheduleEditor(it, vm, isTemporary = tab == 2) }
        vm.jsonDraft?.let { ScheduleJsonDialog(it, vm, isTemporary = tab == 2) }
        Scaffold(
            bottomBar = {
                if (schedule != null) {
                    NavigationBar {
                        listOf(
                                stringResource(R.string.home) to Icons.Default.Home,
                                stringResource(R.string.schedule) to Icons.Default.CalendarMonth,
                                stringResource(R.string.temporary_tab) to
                                    Icons.AutoMirrored.Filled.EventNote,
                                stringResource(R.string.settings) to Icons.Default.Settings,
                            )
                            .forEachIndexed { i, p ->
                                NavigationBarItem(
                                    selected = tab == i,
                                    onClick = { tab = i },
                                    icon = { Icon(p.second, contentDescription = p.first) },
                                    label = { Text(p.first) },
                                )
                            }
                    }
                }
            }
        ) { pad ->
            Box(Modifier.fillMaxSize().padding(pad)) {
                if (schedule == null) Onboarding(vm)
                else
                    when (tab) {
                        0 -> HomeScreen(schedule)
                        1 -> ScheduleScreen(schedule, currentClock().toLocalDate())
                        2 -> TemporaryScheduleScreen(vm, vm.temporary)
                        else -> SettingsScreen(vm, schedule)
                    }
            }
        }
    }
}

@Composable
fun Onboarding(vm: MainViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Default.CalendarMonth,
            null,
            Modifier.size(76.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.app_name), fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.intro),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(26.dp))
        Button({ vm.jsonDraft = "" }, Modifier.fillMaxWidth()) {
            Icon(Icons.Default.FileOpen, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.import_json))
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton({ vm.save(Schedule(), false) }, Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.new_schedule))
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            MainApp(vm)
        }
    }
}
