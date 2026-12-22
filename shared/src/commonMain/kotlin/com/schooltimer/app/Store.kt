package com.schooltimer.app


const val MAIN = "schedule"
const val TEMP = "temporary_schedule"

interface Store {
    fun load(key: String = MAIN): Schedule?
    fun exists(key: String): Boolean
    fun save(key: String, schedule: Schedule): Boolean
    var dark: Boolean
    var accent: Int
    var useDeviceColors: Boolean
}
