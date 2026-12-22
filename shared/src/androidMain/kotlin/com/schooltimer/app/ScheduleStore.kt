package com.schooltimer.app

import android.content.Context
import androidx.core.content.edit

class ScheduleStore(context: Context) : Store {
    private val prefs = context.getSharedPreferences("school_timer", Context.MODE_PRIVATE)

    override fun load(key: String): Schedule? {
        val raw = prefs.all[key] as? String ?: return null
        return try {
            parseScheduleJson(raw)
        } catch (_: ScheduleError) {
            null
        }
    }

    override fun exists(key: String) = prefs.contains(key)

    // The UI needs the commit result before it can discard a draft.
    @android.annotation.SuppressLint("UseKtx")
    override fun save(key: String, schedule: Schedule): Boolean {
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

    override var dark: Boolean
        get() = prefs.all["dark"] as? Boolean ?: false
        set(value) = prefs.edit { putBoolean("dark", value) }

    override var accent: Int
        get() = (prefs.all["accent"] as? Int ?: 0).coerceIn(accentColors.indices)
        set(value) = prefs.edit { putInt("accent", value) }

    override var useDeviceColors: Boolean
        get() = prefs.all["use_device_colors"] as? Boolean ?: false
        set(value) = prefs.edit { putBoolean("use_device_colors", value) }
}
