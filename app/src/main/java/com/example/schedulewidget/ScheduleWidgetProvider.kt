package com.example.schedulewidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidgetProvider : AppWidgetProvider() {

    data class Lesson(
        val p: Int,
        val t: String,
        val r: String,
        val a: String,
        val b: String,
        val r2: String? = null,
        val sub: Boolean = false
    ) {
        val aS: Int get() = toSec(a)
        val bS: Int get() = toSec(b)
    }

    companion object {
        private const val PREFS = "schedule_widget_prefs"
        private const val KEY_DAY = "selected_day"
        private const val KEY_MANUAL = "manual_override"
        private const val KEY_SUB = "odl_s"

        private const val ACTION_SET_DAY = "com.example.schedulewidget.ACTION_SET_DAY"
        private const val ACTION_TOGGLE_SUB = "com.example.schedulewidget.ACTION_TOGGLE_SUB"
        private const val ACTION_SYNC_TODAY = "com.example.schedulewidget.ACTION_SYNC_TODAY"

        private const val EXTRA_DAY = "extra_day"

        private val DAY_NAME = mapOf(
            1 to "В понедельник",
            2 to "Во вторник",
            3 to "В среду",
            4 to "В четверг",
            5 to "В пятницу"
        )

        private val DATA: Map<Int, List<Lesson>> = mapOf(
            1 to listOf(
                Lesson(1, "Кураторский час", "каб. 301", "08:30", "09:50"),
                Lesson(2, "Экономика организации ДФК", "каб. 216", "10:00", "11:20"),
                Lesson(3, "Информатика ДФК", "каб. 306", "11:40", "13:00")
            ),
            2 to listOf(
                Lesson(2, "История", "каб. 301", "10:00", "11:20"),
                Lesson(3, "Русский язык ДИФ ЗАЧЕТ", "каб. 321", "11:40", "13:00"),
                Lesson(4, "Физическая культура", "с/з", "13:30", "14:50")
            ),
            3 to listOf(
                Lesson(3, "Математика ДФК", "каб. 319", "11:40", "13:00"),
                Lesson(4, "Физика ДФК", "каб. 319", "13:30", "14:50"),
                Lesson(5, "История", "каб. 301", "15:00", "16:20")
            ),
            4 to listOf(
                Lesson(3, "Биология", "каб. 214", "11:40", "13:00"),
                Lesson(4, "Обществознание ДФК", "каб. 301", "13:30", "14:50"),
                Lesson(5, "Физическая культура ДФК", "с/з", "15:00", "16:20")
            ),
            5 to listOf(
                Lesson(3, "ДФК Ин язык", "каб. 318", "11:40", "13:00", r2 = "каб. 315", sub = true),
                Lesson(4, "История ДФК", "каб. 301", "13:30", "14:50"),
                Lesson(5, "Биология ДФК", "каб. 214", "15:00", "16:20")
            )
        )

        private fun toSec(hm: String): Int {
            val parts = hm.split(":")
            return (parts[0].toInt() * 60 + parts[1].toInt()) * 60
        }

        private fun fmtDur(m: Int): String =
            if (m >= 60) "${m / 60}ч" + (if (m % 60 != 0) " ${m % 60}м" else "")
            else "$m МИН"

        private fun defaultDay(cal: Calendar): Int {
            val jsDay = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> 0
                Calendar.MONDAY -> 1
                Calendar.TUESDAY -> 2
                Calendar.WEDNESDAY -> 3
                Calendar.THURSDAY -> 4
                Calendar.FRIDAY -> 5
                else -> 6
            }
            if (jsDay == 0 || jsDay == 6) return 1
            val arr = DATA[jsDay] ?: return 1
            val sec = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)
            return if (sec >= arr.last().bS) (jsDay % 5) + 1 else jsDay
        }

        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val cn = ComponentName(context, ScheduleWidgetProvider::class.java)
            val ids = mgr.getAppWidgetIds(cn)
            if (ids.isNotEmpty()) {
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
                    component = cn
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cal = Calendar.getInstance()
        val jsDay = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> 0
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            else -> 6
        }
        val todaySch = if (jsDay in 1..5) jsDay else 1
        val manual = prefs.getBoolean(KEY_MANUAL, false)
        val selectedDay = (if (manual) prefs.getInt(KEY_DAY, defaultDay(cal)) else defaultDay(cal)).coerceIn(1, 5)
        val sub = if (prefs.getInt(KEY_SUB, 1) == 2) 2 else 1

        val secNow = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)
        val dayAll = DATA[selectedDay] ?: DATA.getValue(1)
        val todayAll = DATA[todaySch] ?: DATA.getValue(1)

        val isWeekend = jsDay == 0 || jsDay == 6
        val isPastDay = !isWeekend && selectedDay < jsDay
        val isTodayTab = !isWeekend && selectedDay == jsDay
        val isTomorrowTab = (jsDay in 1..4 && selectedDay == jsDay + 1) || (jsDay == 5 && selectedDay == 1) || (jsDay == 6 && selectedDay == 1)
        val todayFinished = jsDay in 1..5 && secNow >= todayAll.last().bS

        var list = dayAll
        var dayTxt = DAY_NAME[selectedDay] ?: "В понедельник"
        var stTxt = "${if (dayAll.first().p == 2) "КО" else "К"} ${dayAll.first().p} ПАРЕ · К ${dayAll.first().a}"
        var pct = 0
        var isOngoing = false
        var isBreak = false
        var isSoonEnd = false
        var leftMin = 0

        if (isTodayTab) {
            dayTxt = "Сегодня"
            if (todayFinished) {
                stTxt = "ПАРЫ ЗАКОНЧИЛИСЬ"
                pct = 100
            } else {
                stTxt = "СЛЕДУЮЩАЯ ПАРА"
                val rem = dayAll.filter { secNow < it.bS }
                if (rem.isNotEmpty()) {
                    list = rem
                    val cur = rem.first()
                    val idx = dayAll.indexOf(cur)
                    if (secNow in cur.aS until cur.bS) {
                        isOngoing = true
                        val remSec = cur.bS - secNow
                        leftMin = maxOf(1, (remSec + 59) / 60)
                        if (remSec <= 300) {
                            isSoonEnd = true
                            stTxt = "СКОРО ЗВОНОК · ${fmtDur(leftMin)}"
                        } else {
                            stTxt = "СЕЙЧАС ИДЁТ ПАРА"
                        }
                        pct = (((secNow - cur.aS).toFloat() / (cur.bS - cur.aS)) * 100).toInt().coerceIn(2, 100)
                    } else if (secNow < cur.aS && idx > 0) {
                        val prevB = dayAll[idx - 1].bS
                        isBreak = true
                        leftMin = maxOf(1, (cur.aS - secNow + 59) / 60)
                        stTxt = "ПЕРЕМЕНА · ${fmtDur(leftMin)}"
                        if (secNow > prevB && cur.aS > prevB) {
                            pct = (((secNow - prevB).toFloat() / (cur.aS - prevB)) * 100).toInt().coerceIn(2, 100)
                        }
                    }
                }
            }
        } else if (isPastDay) {
            stTxt = "ПАРЫ ЗАКОНЧИЛИСЬ"
            pct = 100
        } else if (isTomorrowTab) {
            dayTxt = "Завтра"
        }

        val c = list.first()
        val roomC = if (c.sub && sub == 2 && c.r2 != null) c.r2 else c.r
        val titleC = if (c.sub) "${c.t} ($sub п/гр)" else c.t
        val pillTxt = if (isOngoing) "${c.p}-Я ПАРА · ${fmtDur(leftMin)}" else "${c.p}-Я ПАРА · ${c.a}–${c.b}"
        val accent = isBreak || isSoonEnd
        val hasSub = dayAll.any { it.sub }

        val dotIds = intArrayOf(R.id.dot_1, R.id.dot_2, R.id.dot_3, R.id.dot_4, R.id.dot_5)
        val rowTitles = intArrayOf(R.id.n1t, R.id.n2t, R.id.n3t)
        val rowSubs = intArrayOf(R.id.n1s, R.id.n2s, R.id.n3s)

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_schedule)
            try {
                views.setTextViewText(R.id.st, stTxt)
                views.setTextColor(R.id.st, if (accent) Color.parseColor("#FDE047") else Color.parseColor("#BFFFFFFF"))
                views.setTextViewText(R.id.pillTop, pillTxt)
                views.setTextViewText(R.id.tt, titleC)
                views.setTextViewText(R.id.rm, roomC)
                views.setTextViewText(R.id.dy, dayTxt)
                views.setTextViewText(R.id.endBadge, "Домой в ${dayAll.last().b}")
                views.setProgressBar(R.id.prog, 100, pct, false)
                views.setInt(R.id.prog, "setProgressDrawable", if (accent) R.drawable.prog_yellow else R.drawable.prog_white)

                views.setViewVisibility(R.id.subBtn, if (hasSub) View.VISIBLE else View.GONE)
                views.setTextViewText(R.id.subBtn, sub.toString())

                for (i in 0..2) {
                    val it = list.getOrNull(i + 1)
                    if (it != null) {
                        val r = if (it.sub && sub == 2 && it.r2 != null) it.r2 else it.r
                        val t = if (it.sub) "${it.t} ($sub п/гр)" else it.t
                        views.setViewVisibility(rowTitles[i], View.VISIBLE)
                        views.setViewVisibility(rowSubs[i], View.VISIBLE)
                        views.setTextViewText(rowTitles[i], t)
                        views.setTextViewText(rowSubs[i], "${it.a}–${it.b} · $r")
                    } else {
                        views.setViewVisibility(rowTitles[i], View.GONE)
                        views.setViewVisibility(rowSubs[i], View.GONE)
                    }
                }

                for (i in dotIds.indices) {
                    val dayNum = i + 1
                    views.setImageViewResource(dotIds[i], if (dayNum == selectedDay) R.drawable.dot_active else R.drawable.dot_idle)
                    views.setOnClickPendingIntent(
                        dotIds[i],
                        broadcast(context, id * 1000 + dayNum, Intent(context, ScheduleWidgetProvider::class.java).apply {
                            action = ACTION_SET_DAY
                            putExtra(EXTRA_DAY, dayNum)
                        })
                    )
                }

                views.setOnClickPendingIntent(R.id.subBtn, broadcast(context, id * 1000 + 13, Intent(context, ScheduleWidgetProvider::class.java).apply {
                    action = ACTION_TOGGLE_SUB
                }))
                views.setOnClickPendingIntent(R.id.widget_root, broadcast(context, id * 1000 + 14, Intent(context, ScheduleWidgetProvider::class.java).apply {
                    action = ACTION_SYNC_TODAY
                }))

                appWidgetManager.updateAppWidget(id, views)
            } catch (_: Throwable) {
                appWidgetManager.updateAppWidget(id, RemoteViews(context.packageName, R.layout.widget_schedule))
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        try {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            when (intent.action) {
                ACTION_SET_DAY -> {
                    val day = intent.getIntExtra(EXTRA_DAY, 1).coerceIn(1, 5)
                    prefs.edit().putBoolean(KEY_MANUAL, true).putInt(KEY_DAY, day).apply()
                    updateAll(context)
                }
                ACTION_TOGGLE_SUB -> {
                    val cur = if (prefs.getInt(KEY_SUB, 1) == 2) 2 else 1
                    prefs.edit().putInt(KEY_SUB, if (cur == 1) 2 else 1).apply()
                    updateAll(context)
                }
                ACTION_SYNC_TODAY -> {
                    prefs.edit().putBoolean(KEY_MANUAL, false).apply()
                    updateAll(context)
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun broadcast(context: Context, code: Int, intent: Intent): PendingIntent =
        PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}
