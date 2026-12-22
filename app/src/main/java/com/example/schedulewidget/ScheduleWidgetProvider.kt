package com.example.schedulewidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class ScheduleWidgetProvider : AppWidgetProvider() {

    data class Lesson(
        val time: String,
        val title: String,
        val room: String,
        val subgroup: Int = 0
    )

    companion object {
        private const val PREFS = "schedule_widget_prefs"
        private const val KEY_DAY = "day_index"
        private const val KEY_SUB = "subgroup"
        private const val KEY_STEP = "lesson_step"

        private const val ACTION_STEP = "com.example.schedulewidget.ACTION_STEP"
        private const val ACTION_DAY = "com.example.schedulewidget.ACTION_DAY"
        private const val ACTION_SUB = "com.example.schedulewidget.ACTION_SUB"
        private const val ACTION_RESET = "com.example.schedulewidget.ACTION_RESET"

        private const val EXTRA_DELTA = "extra_delta"
        private const val EXTRA_SUB = "extra_sub"

        private val DAYS = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ")

        private val DATA: Map<Int, List<Lesson>> = mapOf(
            0 to listOf(
                Lesson("08:30–10:05", "Математика", "ауд. 201", 0),
                Lesson("10:20–11:55", "Программирование", "ауд. 305", 1),
                Lesson("10:20–11:55", "Базы данных", "ауд. 308", 2),
                Lesson("12:15–13:50", "Английский язык", "ауд. 112", 0)
            ),
            1 to listOf(
                Lesson("08:30–10:05", "Физика", "ауд. 402", 0),
                Lesson("10:20–11:55", "Алгоритмы", "ауд. 305", 0)
            ),
            2 to listOf(
                Lesson("10:20–11:55", "Операционные системы", "ауд. 301", 1),
                Lesson("10:20–11:55", "Сети", "ауд. 304", 2),
                Lesson("12:15–13:50", "Философия", "ауд. 105", 0)
            ),
            3 to listOf(
                Lesson("08:30–10:05", "Мобильная разработка", "ауд. 306", 0),
                Lesson("10:20–11:55", "Тестирование", "ауд. 306", 0)
            ),
            4 to listOf(
                Lesson("08:30–10:05", "Физкультура", "зал", 0),
                Lesson("10:20–11:55", "Проектный практикум", "ауд. 210", 0)
            )
        )

        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, ScheduleWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                ScheduleWidgetProvider().onUpdate(context, mgr, ids)
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val day = prefs.getInt(KEY_DAY, 0).coerceIn(0, 4)
        val sub = prefs.getInt(KEY_SUB, 1).let { if (it == 2) 2 else 1 }
        val step = prefs.getInt(KEY_STEP, 0)

        val dayLessons = DATA[day].orEmpty().filter { it.subgroup == 0 || it.subgroup == sub }
        val safeIdx = if (dayLessons.isEmpty()) 0 else step.mod(dayLessons.size)
        val current = dayLessons.getOrNull(safeIdx)

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_schedule)
            val dayLabel = DAYS[day]

            views.setTextViewText(R.id.tv_day_badge, dayLabel)
            views.setTextViewText(R.id.tv_day_title, dayLabel)
            views.setTextViewText(
                R.id.tv_status,
                "Подгр. $sub · ${safeIdx + 1}/${dayLessons.size.coerceAtLeast(1)}"
            )

            if (current != null) {
                views.setTextViewText(R.id.tv_subject, current.title)
                views.setTextViewText(R.id.tv_meta, "${current.time} · ${current.room}")
                val pct = (((safeIdx + 1).toFloat() / dayLessons.size.toFloat()) * 100).toInt()
                views.setProgressBar(R.id.pb_progress, 100, pct, false)
            } else {
                views.setTextViewText(R.id.tv_subject, "Пар нет")
                views.setTextViewText(R.id.tv_meta, "Свободный день")
                views.setProgressBar(R.id.pb_progress, 100, 0, false)
            }

            val dotIds = intArrayOf(R.id.dot_0, R.id.dot_1, R.id.dot_2, R.id.dot_3, R.id.dot_4)
            for (i in dotIds.indices) {
                views.setInt(
                    dotIds[i],
                    "setBackgroundResource",
                    if (i == day) R.drawable.dot_active else R.drawable.dot_idle
                )
            }

            views.setOnClickPendingIntent(
                R.id.tv_subject,
                pendingBroadcast(context, id * 10 + 1, Intent(context, ScheduleWidgetProvider::class.java).apply {
                    action = ACTION_STEP
                    putExtra(EXTRA_DELTA, 1)
                })
            )
            views.setOnClickPendingIntent(
                R.id.btn_prev_day,
                pendingBroadcast(context, id * 10 + 2, Intent(context, ScheduleWidgetProvider::class.java).apply {
                    action = ACTION_DAY
                    putExtra(EXTRA_DELTA, -1)
                })
            )
            views.setOnClickPendingIntent(
                R.id.btn_next_day,
                pendingBroadcast(context, id * 10 + 3, Intent(context, ScheduleWidgetProvider::class.java).apply {
                    action = ACTION_DAY
                    putExtra(EXTRA_DELTA, 1)
                })
            )
            views.setOnClickPendingIntent(
                R.id.btn_sub_1,
                pendingBroadcast(context, id * 10 + 4, Intent(context, ScheduleWidgetProvider::class.java).apply {
                    action = ACTION_SUB
                    putExtra(EXTRA_SUB, 1)
                })
            )
            views.setOnClickPendingIntent(
                R.id.btn_sub_2,
                pendingBroadcast(context, id * 10 + 5, Intent(context, ScheduleWidgetProvider::class.java).apply {
                    action = ACTION_SUB
                    putExtra(EXTRA_SUB, 2)
                })
            )
            views.setOnClickPendingIntent(
                R.id.btn_reset,
                pendingBroadcast(context, id * 10 + 6, Intent(context, ScheduleWidgetProvider::class.java).apply {
                    action = ACTION_RESET
                })
            )

            try {
                appWidgetManager.updateAppWidget(id, views)
            } catch (_: Throwable) {
                val fallback = RemoteViews(context.packageName, R.layout.widget_schedule)
                appWidgetManager.updateAppWidget(id, fallback)
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        when (intent.action) {
            ACTION_STEP -> {
                val delta = intent.getIntExtra(EXTRA_DELTA, 1)
                val next = prefs.getInt(KEY_STEP, 0) + delta
                prefs.edit().putInt(KEY_STEP, next).apply()
                updateAll(context)
            }
            ACTION_DAY -> {
                val delta = intent.getIntExtra(EXTRA_DELTA, 1)
                val nextDay = (prefs.getInt(KEY_DAY, 0) + delta).mod(5)
                prefs.edit().putInt(KEY_DAY, nextDay).putInt(KEY_STEP, 0).apply()
                updateAll(context)
            }
            ACTION_SUB -> {
                val sub = intent.getIntExtra(EXTRA_SUB, 1)
                prefs.edit().putInt(KEY_SUB, sub).putInt(KEY_STEP, 0).apply()
                updateAll(context)
            }
            ACTION_RESET -> {
                prefs.edit().putInt(KEY_DAY, 0).putInt(KEY_SUB, 1).putInt(KEY_STEP, 0).apply()
                updateAll(context)
            }
        }
    }

    private fun pendingBroadcast(context: Context, requestCode: Int, intent: Intent): PendingIntent {
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }
}
