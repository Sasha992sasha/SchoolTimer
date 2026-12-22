package com.schooltimer.app

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schooltimer.app.resources.*
import org.jetbrains.compose.resources.StringResource
import kotlinx.coroutines.*

class MainViewModel(
    private val store: Store,
    private val onMainSaved: (Schedule) -> Unit,
) : ViewModel() {
    var schedule by mutableStateOf<Schedule?>(null)
        private set

    var temporary by mutableStateOf<Schedule?>(null)
        private set

    var ready by mutableStateOf(false)
        private set

    var error by mutableStateOf<StringResource?>(null)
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
                if (invalid) error = Res.string.read_error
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
        error = null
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
                error = Res.string.save_error
                return@launch
            }
            if (isTemporary) temporary = value else schedule = value
            closeDialog()
            if (!isTemporary)
                withContext(Dispatchers.IO) { onMainSaved(value) }
        }
    }
}
