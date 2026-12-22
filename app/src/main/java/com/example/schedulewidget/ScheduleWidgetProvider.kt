package com.example.schedulewidget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import java.time.DayOfWeek
import java.time.LocalDate

class ScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val scheduleText = when (LocalDate.now().dayOfWeek) {
            DayOfWeek.MONDAY -> "09:00 — Математика\n11:00 — Физика"
            DayOfWeek.TUESDAY -> "10:00 — Информатика\n12:30 — Английский"
            DayOfWeek.WEDNESDAY -> "09:00 — Алгоритмы\n11:00 — Базы данных"
            DayOfWeek.THURSDAY -> "10:00 — Сети\n12:00 — Практика"
            DayOfWeek.FRIDAY -> "09:30 — Проект"
            else -> "Пар нет / проверь расписание"
        }

        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_schedule)
            views.setTextViewText(R.id.tv_title, "Расписание")
            views.setTextViewText(R.id.tv_lessons, scheduleText)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
