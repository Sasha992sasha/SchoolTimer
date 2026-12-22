package com.schooltimer.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import java.time.ZonedDateTime
import kotlinx.datetime.toKotlinLocalDate
import kotlinx.datetime.toKotlinLocalTime
import java.util.concurrent.Executors

class SchoolWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        refresh(context)

    override fun onDisabled(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(refreshIntent(context))
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_REFRESH,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> refresh(context)
            else -> super.onReceive(context, intent)
        }
    }

    private fun refresh(context: Context) {
        val pending = goAsync()
        executor.execute {
            try {
                updateAll(context)
            } finally {
                pending?.finish()
            }
        }
    }

    companion object {
        private const val ACTION_REFRESH = "com.schooltimer.app.REFRESH"
        private val executor = Executors.newSingleThreadExecutor()
        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        private fun refreshIntent(context: Context) =
            PendingIntent.getBroadcast(
                context,
                0,
                Intent(context, SchoolWidget::class.java).setAction(ACTION_REFRESH),
                FLAGS,
            )

        @Synchronized
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SchoolWidget::class.java))
            val alarm = context.getSystemService(AlarmManager::class.java)
            val refresh = refreshIntent(context)
            alarm.cancel(refresh)
            if (ids.isEmpty()) return

            val schedule = ScheduleStore(context).load()
            val now = ZonedDateTime.now()
            val state = schedule?.let { calculate(it, now.toLocalTime().toKotlinLocalTime(), now.toLocalDate().toKotlinLocalDate()) }
            val views = RemoteViews(context.packageName, R.layout.widget)
            val subject =
                when (state?.state) {
                    null -> context.getString(R.string.widget_import)
                    SchoolState.LESSON ->
                        state.currentSubject ?: context.getString(R.string.widget_lesson)
                    SchoolState.BREAK -> context.getString(R.string.widget_break)
                    SchoolState.BEFORE -> context.getString(R.string.widget_before)
                    SchoolState.AFTER -> context.getString(R.string.widget_after)
                    SchoolState.EMPTY -> context.getString(R.string.widget_empty)
                }
            views.setTextViewText(R.id.widget_subject, subject)
            val running = state != null && state.remaining > 0
            views.setViewVisibility(R.id.widget_time, if (running) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.widget_countdown, if (running) View.VISIBLE else View.GONE)
            views.setTextViewText(R.id.widget_time, if (state == null) "—" else "✓")
            if (state != null) {
                val transition =
                    if (running) now.withNano(0).plusSeconds(state.remaining)
                    else now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                val target = transition.toInstant().toEpochMilli()
                // The launcher ticks the countdown. Only wake the provider at phase changes.
                views.setChronometerCountDown(R.id.widget_countdown, true)
                views.setChronometer(
                    R.id.widget_countdown,
                    SystemClock.elapsedRealtime() + target - System.currentTimeMillis(),
                    null,
                    running,
                )
                alarm.set(AlarmManager.RTC, target, refresh)
            }
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    FLAGS,
                ),
            )
            views.setOnClickPendingIntent(R.id.widget_refresh, refresh)
            manager.updateAppWidget(ids, views)
        }
    }
}
