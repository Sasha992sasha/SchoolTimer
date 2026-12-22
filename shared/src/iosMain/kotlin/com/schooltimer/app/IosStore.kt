@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.schooltimer.app

import kotlin.time.Clock
import kotlinx.cinterop.*
import platform.Foundation.*

internal fun String.utf8(): NSData {
    val bytes = encodeToByteArray()
    if (bytes.isEmpty()) return NSData()
    return bytes.usePinned { NSData.create(bytes = it.addressOf(0), length = bytes.size.toULong()) }
}

internal fun NSData.decodeUtf8() =
    NSString.create(data = this, encoding = NSUTF8StringEncoding)?.toString()

internal class IosStore(
    private val directory: String = NSSearchPathForDirectoriesInDomains(
        NSApplicationSupportDirectory, NSUserDomainMask, true
    ).first() as String,
    private val prefs: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) : Store {
    private val files = NSFileManager.defaultManager
    private fun path(key: String) = "$directory/$key.json"

    override fun exists(key: String) = files.fileExistsAtPath(path(key))

    override fun load(key: String): Schedule? {
        val text = NSData.dataWithContentsOfFile(path(key))?.decodeUtf8() ?: return null
        return try {
            parseScheduleJson(text)
        } catch (_: ScheduleError) {
            null
        }
    }

    override fun save(key: String, schedule: Schedule): Boolean {
        if (!files.createDirectoryAtPath(directory, true, null, null)) return false
        if (exists(key) && load(key) == null) {
            val backup = path("${key}_backup_${Clock.System.now().toEpochMilliseconds()}")
            if (!files.copyItemAtPath(path(key), backup, null)) return false
        }
        return scheduleJson.encodeToString(schedule).utf8().writeToFile(path(key), atomically = true)
    }

    override var dark: Boolean
        get() = prefs.boolForKey("dark")
        set(value) = prefs.setBool(value, "dark")

    override var accent: Int
        get() = prefs.integerForKey("accent").toInt().coerceIn(accentColors.indices)
        set(value) = prefs.setInteger(value.toLong(), "accent")

    override var useDeviceColors: Boolean = false
}
