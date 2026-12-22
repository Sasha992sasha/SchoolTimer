@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.schooltimer.app

import androidx.compose.runtime.*
import androidx.compose.ui.interop.LocalUIViewController
import com.schooltimer.app.resources.*
import kotlinx.coroutines.*
import platform.Foundation.*
import platform.UIKit.*
import platform.UniformTypeIdentifiers.*
import platform.darwin.NSObject

// UIKit keeps the delegate weakly. The composition owns it until the picker closes.
private class PickerDelegate : NSObject(), UIDocumentPickerDelegateProtocol {
    var finish: ((NSURL?) -> Unit)? = null

    private fun complete(url: NSURL?) {
        val callback = finish
        finish = null
        callback?.invoke(url)
    }

    override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) =
        complete(didPickDocumentsAtURLs.firstOrNull() as? NSURL)

    override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = complete(null)
}

private fun UIViewController.presentPicker(picker: UIDocumentPickerViewController, delegate: PickerDelegate) {
    picker.delegate = delegate
    var host = this
    while (true) host = host.presentedViewController ?: break
    host.presentViewController(picker, true, null)
}

internal fun readDocument(url: NSURL): String {
    val path = url.path ?: throw ScheduleError(Res.string.open_error)
    val size = NSFileManager.defaultManager.attributesOfItemAtPath(path, null)?.get(NSFileSize) as? NSNumber
    if (size != null && size.longLongValue > MAX_CHARS * 3L) throw ScheduleError(Res.string.too_large)
    val text = NSData.dataWithContentsOfFile(path)?.decodeUtf8() ?: throw ScheduleError(Res.string.open_error)
    if (text.length > MAX_CHARS) throw ScheduleError(Res.string.too_large)
    return text
}

@Composable
internal actual fun rememberDocumentImport(
    busy: (Boolean) -> Unit,
    success: (String) -> Unit,
    failure: (ScheduleError) -> Unit,
): () -> Unit {
    val host = LocalUIViewController.current
    val scope = rememberCoroutineScope()
    val delegate = remember { PickerDelegate() }
    return {
        val picker = UIDocumentPickerViewController(
            forOpeningContentTypes = listOf(UTTypeJSON, UTTypePlainText), asCopy = true
        )
        delegate.finish = { url ->
            if (url != null) scope.launch {
                busy(true)
                try {
                    success(withContext(Dispatchers.IO) {
                        try {
                            readDocument(url)
                        } finally {
                            // asCopy gives us a sandbox copy, never the user’s original.
                            NSFileManager.defaultManager.removeItemAtURL(url, null)
                        }
                    })
                } catch (problem: ScheduleError) {
                    failure(problem)
                } finally {
                    busy(false)
                }
            }
        }
        host.presentPicker(picker, delegate)
    }
}

@Composable
internal actual fun rememberDocumentExport(schedule: Schedule?, result: (Boolean) -> Unit): (String) -> Unit {
    val host = LocalUIViewController.current
    val delegate = remember { PickerDelegate() }
    val scope = rememberCoroutineScope()
    return { name ->
        if (schedule != null) scope.launch {
            val path = NSTemporaryDirectory() + "/" + name
            val written = withContext(Dispatchers.IO) {
                scheduleJson.encodeToString(schedule).utf8().writeToFile(path, atomically = true)
            }
            if (!written) {
                result(false)
                return@launch
            }
            val picker = UIDocumentPickerViewController(
                forExportingURLs = listOf(NSURL.fileURLWithPath(path)), asCopy = true
            )
            delegate.finish = { url ->
                NSFileManager.defaultManager.removeItemAtPath(path, null)
                if (url != null) result(true)
            }
            host.presentPicker(picker, delegate)
        }
    }
}
