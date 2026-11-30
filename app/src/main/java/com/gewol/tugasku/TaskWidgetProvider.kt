package com.gewol.tugasku

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.gewol.tugasku.ui.relativeLabel

class TaskWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, manager, appWidgetId, newOptions)
        update(context, manager, appWidgetId, newOptions)
    }

    companion object {
        private val ROWS = intArrayOf(R.id.w_row_1, R.id.w_row_2, R.id.w_row_3, R.id.w_row_4, R.id.w_row_5)
        private val TITLES = intArrayOf(R.id.w_title_1, R.id.w_title_2, R.id.w_title_3, R.id.w_title_4, R.id.w_title_5)
        private val TIMES = intArrayOf(R.id.w_info_1, R.id.w_info_2, R.id.w_info_3, R.id.w_info_4, R.id.w_info_5)
        private val SUBJECTS = intArrayOf(R.id.w_subject_1, R.id.w_subject_2, R.id.w_subject_3, R.id.w_subject_4, R.id.w_subject_5)

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TaskWidgetProvider::class.java))
            ids.forEach { update(context, manager, it) }
        }

        private fun update(
            context: Context,
            manager: AppWidgetManager,
            id: Int,
            options: Bundle? = manager.getAppWidgetOptions(id)
        ) {
            val now = System.currentTimeMillis()
            val ctx = LocaleHelper.wrap(context)
            val active = TaskStore(context).load()
                .filter { !it.done && it.deletedAt == 0L }
                .sortedBy { it.deadline }

            val rowCount = visibleRowCount(options)
            val compactWidth = isCompact(options)
            val shown = active.take(rowCount)

            val views = RemoteViews(context.packageName, R.layout.widget_tasks)
            views.setTextViewText(
                R.id.w_count,
                ctx.resources.getQuantityString(R.plurals.widget_count, active.size, active.size)
            )
            views.setViewVisibility(R.id.w_chevron, if (compactWidth) View.GONE else View.VISIBLE)
            views.setTextViewText(R.id.w_empty, ctx.getString(R.string.widget_empty))
            views.setViewVisibility(R.id.w_empty, if (active.isEmpty()) View.VISIBLE else View.GONE)

            for (i in ROWS.indices) {
                val task = shown.getOrNull(i)
                if (task == null) {
                    views.setViewVisibility(ROWS[i], View.GONE)
                    continue
                }
                views.setViewVisibility(ROWS[i], View.VISIBLE)
                views.setTextViewText(TITLES[i], task.title)
                views.setTextViewText(TIMES[i], relativeLabel(ctx, task.deadline, now))
                views.setTextViewText(SUBJECTS[i], task.subject)
                views.setViewVisibility(
                    SUBJECTS[i],
                    if (!compactWidth && task.subject.isNotBlank()) View.VISIBLE else View.GONE
                )
            }

            val open = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.w_root, open)
            manager.updateAppWidget(id, views)
        }

        private fun visibleRowCount(options: Bundle?): Int {
            val height = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                ?.takeIf { it > 0 }
                ?: options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
                ?: 0
            if (height <= 0) return 3
            return when {
                height < 130 -> 1
                height < 170 -> 2
                height < 210 -> 3
                height < 250 -> 4
                else -> ROWS.size
            }
        }

        private fun isCompact(options: Bundle?): Boolean {
            val width = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
            return width in 1..219
        }
    }
}
