package com.mrx7014.aivo.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.mrx7014.aivo.MainActivity
import com.mrx7014.aivo.R

/**
 * Resizable home screen widget offering quick access to New chat, Voice chat, and Private chat.
 *
 * Privacy & security invariant:
 * - Never displays any chat content, conversation titles, or model names.
 * - Never exposes or unlocks Uncensored chats from outside the app.
 */
class AivoQuickActionsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            val options = appWidgetManager.getAppWidgetOptions(widgetId)
            updateWidget(context, appWidgetManager, widgetId, options)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidget(context, appWidgetManager, appWidgetId, newOptions)
    }

    private fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        options: Bundle
    ) {
        val minWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
        val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 64)
        val showLabels = minWidthDp >= 230
        val showHeader = minHeightDp >= 96

        val views = RemoteViews(context.packageName, R.layout.widget_aivo_quick_actions).apply {
            setViewVisibility(R.id.widget_header, if (showHeader) View.VISIBLE else View.GONE)
            val labelVis = if (showLabels) View.VISIBLE else View.GONE
            setViewVisibility(R.id.widget_label_new_chat, labelVis)
            setViewVisibility(R.id.widget_label_voice_chat, labelVis)
            setViewVisibility(R.id.widget_label_private_chat, labelVis)

            setOnClickPendingIntent(
                R.id.widget_btn_new_chat,
                buildLaunchPendingIntent(context, MainActivity.ACTION_SHORTCUT_NEW_CHAT, 1001)
            )
            setOnClickPendingIntent(
                R.id.widget_btn_voice_chat,
                buildLaunchPendingIntent(context, MainActivity.ACTION_SHORTCUT_VOICE_CHAT, 1002)
            )
            setOnClickPendingIntent(
                R.id.widget_btn_private_chat,
                buildLaunchPendingIntent(context, MainActivity.ACTION_SHORTCUT_PRIVATE_CHAT, 1003)
            )
        }

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    private fun buildLaunchPendingIntent(
        context: Context,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
