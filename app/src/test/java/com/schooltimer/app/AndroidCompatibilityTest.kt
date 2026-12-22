package com.schooltimer.app

import android.os.Build
import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import java.io.File
import kotlin.test.*
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [26, 31, 37])
class AndroidCompatibilityTest {
    private val app get() = RuntimeEnvironment.getApplication()
    private val prefs get() = app.getSharedPreferences("school_timer", 0)
    private val example get() = parseScheduleJson(File("../docs/example.json").readText())

    @Test
    fun priorInstallLoadsWithoutRewriting() {
        val old = """{"schoolName":"Школа","schedule":{"monday":[null,"Мова"]}}"""
        prefs.edit()
            .putString("schedule", old)
            .putString("temporary_schedule", scheduleJson.encodeToString(example))
            .putBoolean("dark", true)
            .putInt("accent", 3)
            .commit()
        val original = prefs.all
        val store = ScheduleStore(app)
        assertEquals(parseScheduleJson(old), store.load())
        assertEquals(example, store.load(TEMP))
        assertEquals(3, store.accent)
        assertTrue(store.dark)
        assertFalse(store.useDeviceColors)
        assertEquals(original, prefs.all)
    }

    @Test
    fun mainAndTemporaryRemainIndependent() {
        val store = ScheduleStore(app)
        store.accent = 6
        store.useDeviceColors = true
        store.dark = true
        assertTrue(store.save(MAIN, example))
        assertTrue(store.save(TEMP, Schedule(schoolName = "T")))
        val reopened = ScheduleStore(app)
        assertTrue(reopened.dark && reopened.useDeviceColors)
        assertEquals(6, reopened.accent)
        assertEquals(example, reopened.load())
        assertEquals("T", reopened.load(TEMP)?.schoolName)
        assertTrue(prefs.getBoolean("has_schedule", false))
    }

    @Test
    fun preserveBrokenDataOnReplacement() {
        for (key in listOf(MAIN, TEMP)) {
            prefs.edit().putString(key, "broken").putInt("accent", 23).commit()
            val store = ScheduleStore(app)
            assertNull(store.load(key))
            assertEquals(6, store.accent)
            assertTrue(store.save(key, example))
            assertTrue(prefs.all.any { it.key.startsWith("${key}_backup_") && it.value == "broken" })
        }
    }

    @Test
    fun resumeKeepsStateAndDraft() {
        assertTrue(ScheduleStore(app).save(MAIN, example))
        if (Build.VERSION.SDK_INT < 33) {
            // Robolectric does not grant this merged AndroidX signature permission automatically.
            shadowOf(app).grantPermissions("com.schooltimer.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        }
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val vm = ViewModelProvider(activity.get())[MainViewModel::class.java]
            val deadline = System.nanoTime() + 5_000_000_000L
            while (!vm.ready && System.nanoTime() < deadline) {
                Thread.sleep(10)
                shadowOf(Looper.getMainLooper()).idle()
            }
            assertEquals(example, vm.schedule)
            vm.jsonDraft = "draft"
            activity.pause().stop().restart().start().resume()
            assertSame(vm, ViewModelProvider(activity.get())[MainViewModel::class.java])
            assertEquals("draft", vm.jsonDraft)
            assertEquals(example, vm.schedule)
        } finally {
            activity.pause().stop().destroy()
        }
    }
}
