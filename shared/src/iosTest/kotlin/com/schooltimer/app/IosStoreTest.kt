@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.schooltimer.app

import com.schooltimer.app.resources.*
import kotlin.test.*
import platform.Foundation.*

class IosStoreTest {
    @Test
    fun separateSchedulesSettingsAndRecovery() {
        val suite = NSUUID().UUIDString
        val folder = NSTemporaryDirectory() + "/" + suite
        val defaults = NSUserDefaults(suiteName = suite)
        val files = NSFileManager.defaultManager
        try {
            val store = IosStore(folder, defaults)
            val main = parseScheduleJson("""{"schedule":{"monday":["Мова",null,"Math 📚"]}}""")
            val temp = main.copy(version = 2, schoolName = "Exam")
            assertTrue(store.save(MAIN, main))
            assertTrue(store.save(TEMP, temp))
            store.dark = true
            store.accent = 6
            val reopened = IosStore(folder, defaults)
            assertEquals(main, reopened.load())
            assertEquals(temp, reopened.load(TEMP))
            assertTrue(reopened.dark)
            assertEquals(6, reopened.accent)
            val path = "$folder/schedule.json"
            val url = NSURL.fileURLWithPath(path)
            assertEquals(main, parseScheduleJson(readDocument(url)))
            assertTrue("broken".utf8().writeToFile(path, atomically = true))
            assertNull(reopened.load())
            assertTrue(reopened.save(MAIN, main))
            val backup = files.contentsOfDirectoryAtPath(folder, null)!!.filterIsInstance<String>()
                .single { it.startsWith("schedule_backup_") }
            assertEquals("broken", readDocument(NSURL.fileURLWithPath("$folder/$backup")))
            assertEquals(temp, reopened.load(TEMP))
        } finally {
            defaults.removePersistentDomainForName(suite)
            files.removeItemAtPath(folder, null)
        }
    }

    @Test
    fun textLimitUsesUtf16Length() {
        val path = NSTemporaryDirectory() + "/" + NSUUID().UUIDString
        val url = NSURL.fileURLWithPath(path)
        try {
            val text = "Ж".repeat(MAX_CHARS)
            assertTrue(text.utf8().writeToFile(path, atomically = true))
            assertEquals(text, readDocument(url))
            assertTrue((text + "a").utf8().writeToFile(path, atomically = true))
            assertEquals(Res.string.too_large, assertFailsWith<ScheduleError> { readDocument(url) }.label)
        } finally {
            NSFileManager.defaultManager.removeItemAtPath(path, null)
        }
    }
}
