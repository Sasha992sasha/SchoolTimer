package com.schooltimer.app

import android.app.Application
import android.content.Context
import androidx.compose.runtime.*
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAIN = "schedule"
private const val TEMP = "temporary_schedule"

class ScheduleStore(context: Context) {
    private val prefs = context.getSharedPreferences("school_timer", Context.MODE_PRIVATE)

    fun load(key: String = MAIN): Schedule? {
        val raw = prefs.all[key] as? String ?: return null
        return try {
            parseScheduleJson(raw)
        } catch (_: ScheduleError) {
            null
        }
    }

    fun exists(key: String) = prefs.contains(key)

    // The UI needs the commit result before it can discard a draft.
    @android.annotation.SuppressLint("UseKtx")
    fun save(key: String, schedule: Schedule): Boolean {
        val update = prefs.edit()
        if (exists(key) && load(key) == null) {
            // Keep unreadable data available for recovery even after a deliberate replacement.
            update.putString(
                "${key}_backup_${System.currentTimeMillis()}",
                prefs.all[key].toString(),
            )
        }
        update.putString(key, scheduleJson.encodeToString(schedule))
        if (key == MAIN) update.putBoolean("has_schedule", true)
        return update.commit()
    }

    var dark: Boolean
        get() = prefs.all["dark"] as? Boolean ?: false
        set(value) = prefs.edit { putBoolean("dark", value) }

    var accent: Int
        get() = (prefs.all["accent"] as? Int ?: 0).coerceIn(accentColors.indices)
        set(value) = prefs.edit { putInt("accent", value) }

    var useDeviceColors: Boolean
        get() = prefs.all["use_device_colors"] as? Boolean ?: false
        set(value) = prefs.edit { putBoolean("use_device_colors", value) }
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = ScheduleStore(app)
    var schedule by mutableStateOf<Schedule?>(null)
        private set

    var temporary by mutableStateOf<Schedule?>(null)
        private set

    var ready by mutableStateOf(false)
        private set

    var error by mutableIntStateOf(0)
        private set

    var saving by mutableStateOf(false)
        private set

    var dark by mutableStateOf(false)
        private set

    var accent by mutableIntStateOf(0)
        private set

    var useDeviceColors by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val main = store.load()
            val extra = store.load(TEMP)
            val invalid =
                (main == null && store.exists(MAIN)) || (extra == null && store.exists(TEMP))
            val night = store.dark
            val color = store.accent
            val deviceColors = store.useDeviceColors
            withContext(Dispatchers.Main) {
                schedule = main
                temporary = extra
                dark = night
                accent = color
                useDeviceColors = deviceColors
                if (invalid) error = R.string.read_error
                ready = true
            }
        }
    }

    // Drafts survive rotation without putting potentially large JSON into a saved-state Bundle.
    var editorDraft by mutableStateOf<Schedule?>(null)
    var jsonDraft by mutableStateOf<String?>(null)

    fun closeDialog() {
        if (!saving) {
            editorDraft = null
            jsonDraft = null
        }
    }

    fun dismissError() {
        error = 0
    }

    fun toggleDark() {
        dark = !dark
        store.dark = dark
    }

    fun updateAccent(value: Int) {
        accent = value
        store.accent = value
    }

    fun updateDeviceColors(enabled: Boolean) {
        useDeviceColors = enabled
        store.useDeviceColors = enabled
    }

    fun save(value: Schedule, isTemporary: Boolean) {
        if (saving) return
        saving = true
        viewModelScope.launch {
            val key = if (isTemporary) TEMP else MAIN
            val success = withContext(Dispatchers.IO) { store.save(key, value) }
            saving = false
            if (!success) {
                error = R.string.save_error
                return@launch
            }
            if (isTemporary) temporary = value else schedule = value
            closeDialog()
            if (!isTemporary)
                withContext(Dispatchers.IO) { SchoolWidget.updateAll(getApplication()) }
        }
    }
}
