package com.schooltimer.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import java.time.ZonedDateTime

class SchoolWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
        scheduleUpdates(context)
    }

    override fun onEnabled(context: Context) {
        scheduleUpdates(context)
    }

    override fun onDisabled(context: Context) {
        cancelUpdates(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            updateAll(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.schooltimer.app.REFRESH"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SchoolWidget::class.java))
            ids.forEach { update(context, manager, it) }
        }

        private fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val schedule = ScheduleStore(context).load()
            val views = RemoteViews(context.packageName, R.layout.widget)
            val now = ZonedDateTime.now()
            val state = schedule?.let { calculate(it, now.toLocalTime(), now.toLocalDate()) }

            views.setTextViewText(R.id.widget_title, context.getString(R.string.app_name))

            if (state == null) {
                views.setTextViewText(R.id.widget_subject, "Імпортуй розклад")
                views.setTextViewText(R.id.widget_time, "—")
            } else {
                views.setTextViewText(R.id.widget_subject, when (state.state) {
                    SchoolState.LESSON -> state.currentSubject ?: "Урок"
                    SchoolState.BREAK -> "Перерва"
                    SchoolState.BEFORE -> "До першого уроку"
                    SchoolState.AFTER -> "На сьогодні все 🎉"
                    SchoolState.EMPTY -> "Сьогодні без уроків"
                })

                views.setTextViewText(R.id.widget_time, when (state.state) {
                    SchoolState.LESSON, SchoolState.BREAK, SchoolState.BEFORE -> formatDuration(state.remaining)
                    else -> "✓"
                })
            }

            // Open app on click
            val openApp = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)

            // Refresh on click
            val refresh = PendingIntent.getBroadcast(
                context, 0,
                Intent(context, SchoolWidget::class.java).apply { action = ACTION_REFRESH },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh, refresh)

            manager.updateAppWidget(id, views)
        }

        fun scheduleUpdates(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + 60000L,
                60000L,
                refreshPendingIntent(context)
            )
        }

        fun cancelUpdates(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(refreshPendingIntent(context))
        }

        private fun refreshPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, SchoolWidget::class.java).apply { action = ACTION_REFRESH }
            return PendingIntent.getBroadcast(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
