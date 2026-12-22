package com.schooltimer.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val app = application
            val vm = viewModel {
                MainViewModel(ScheduleStore(app)) { SchoolWidget.updateAll(app) }
            }
            MainApp(vm, BuildConfig.VERSION_NAME)
        }
    }
}
