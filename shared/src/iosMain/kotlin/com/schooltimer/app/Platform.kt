package com.schooltimer.app

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.ComposeUIViewController
import androidx.compose.ui.interop.LocalUIViewController
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import platform.Foundation.*
import platform.UIKit.*

fun mainViewController(publish: (String) -> Unit): UIViewController = ComposeUIViewController {
    val store = remember { IosStore() }
    val vm = viewModel { MainViewModel(store) {} }
    val version = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as String
    WidgetUpdates(vm.schedule, publish)
    MainApp(vm, version)
}

internal actual val supportsDeviceColors = false

@Composable
internal actual fun platformColors(dark: Boolean, accentColor: Color, useDeviceColors: Boolean) =
    if (dark) darkColorScheme(primary = accentColor) else lightColorScheme(primary = accentColor)

@Composable
internal actual fun SystemBars(dark: Boolean) {
    val controller = LocalUIViewController.current
    SideEffect {
        controller.overrideUserInterfaceStyle = if (dark) UIUserInterfaceStyle.UIUserInterfaceStyleDark
            else UIUserInterfaceStyle.UIUserInterfaceStyleLight
        controller.setNeedsStatusBarAppearanceUpdate()
    }
}

@Composable
internal actual fun ObserveClockChanges(changed: () -> Unit) {
    val notify by rememberUpdatedState(changed)
    DisposableEffect(Unit) {
        val center = NSNotificationCenter.defaultCenter
        val tokens = listOf(
            UIApplicationSignificantTimeChangeNotification,
            NSSystemTimeZoneDidChangeNotification,
            UIApplicationDidBecomeActiveNotification,
        ).map { name ->
            center.addObserverForName(name, null, NSOperationQueue.mainQueue) { notify() }
        }
        onDispose { tokens.forEach { center.removeObserver(it) } }
    }
}

@Composable
internal actual fun Notice(text: String, dismiss: () -> Unit) {
    val controller = LocalUIViewController.current
    LaunchedEffect(text) {
        val alert = UIAlertController.alertControllerWithTitle(null, text, UIAlertControllerStyleAlert)
        controller.presentViewController(alert, true, null)
        try {
            delay(3000)
        } finally {
            alert.dismissViewControllerAnimated(true, null)
        }
        dismiss()
    }
}

@Composable
internal actual fun rememberOpenLink(failed: () -> Unit): (String) -> Unit = { link ->
    UIApplication.sharedApplication.openURL(requireNotNull(NSURL.URLWithString(link)), emptyMap<Any?, Any>()) {
        if (!it) failed()
    }
}
