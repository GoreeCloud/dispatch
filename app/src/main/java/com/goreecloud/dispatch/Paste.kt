package com.goreecloud.dispatch

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews

/** Which of the approved sizes fits. */
enum class WidgetSize {
    WIDE, SMALL, BUTTON;
    companion object {
        const val WIDE_AT = 230
        const val SMALL_AT = 110
        fun of(width: Int, height: Int): WidgetSize =
            if (width >= WIDE_AT) WIDE else if (height >= SMALL_AT) SMALL else BUTTON
    }
}

/** “Paste link” on the home screen. It never sees the clipboard itself; only a tap opens [PasteActivity]. */
class PasteWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        ids.forEach { manager.updateAppWidget(it, views(context, manager.getAppWidgetOptions(it))) }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        manager.updateAppWidget(id, views(context, options))

    private fun views(context: Context, options: Bundle): RemoteViews =
        if (Build.VERSION.SDK_INT >= 31) RemoteViews(mapOf(
            SizeF(WidgetSize.WIDE_AT.toFloat(), 60f) to view(context, WidgetSize.WIDE),
            SizeF(120f, WidgetSize.SMALL_AT.toFloat()) to view(context, WidgetSize.SMALL),
            SizeF(120f, 60f) to view(context, WidgetSize.BUTTON)))
        else view(context, WidgetSize.of(options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, WidgetSize.WIDE_AT),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 60)))

    private fun view(context: Context, size: WidgetSize): RemoteViews {
        val open = PendingIntent.getActivity(context, 0,
            Intent(context, PasteActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE)
        return RemoteViews(context.packageName, if (size == WidgetSize.WIDE) R.layout.widget_wide else R.layout.widget_small).apply {
            if (size == WidgetSize.BUTTON) setViewVisibility(R.id.widget_picture, View.GONE)
            setOnClickPendingIntent(android.R.id.background, open)
            setOnClickPendingIntent(R.id.widget_paste, open)
        }
    }
}

/** Reads the copied link once, when the person asked for it, and hands it to the sheet. */
class PasteActivity : Activity() {
    private var done = false

    // Android gives the clipboard only to the app in front, and that is known here.
    override fun onWindowFocusChanged(focused: Boolean) {
        super.onWindowFocusChanged(focused)
        if (!focused || done) return
        done = true
        startActivity(OpenActivity.show(this, copiedLink(this)))
        finish()
    }

    companion object {
        /** The copied text only. Copied files and other content are never opened to look for a link. */
        fun copiedLink(context: Context): WebLink? = try {
            context.getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)
                ?.let { it.text?.toString() ?: it.uri?.toString() }?.trim()?.let(WebLink::parse)
        } catch (_: RuntimeException) { null }
    }
}
