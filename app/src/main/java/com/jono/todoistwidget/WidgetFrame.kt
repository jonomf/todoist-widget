package com.jono.todoistwidget

import android.appwidget.AppWidgetHostView
import android.content.Context
import android.view.View
import android.widget.RemoteViews

/**
 * A place for one of our widgets inside the app. Android fills a widget's list only when it's in an
 * [AppWidgetHostView]; anywhere else the list stays empty.
 */
class WidgetFrame(ctx: Context) : AppWidgetHostView(ctx) {
    private var shown: View? = null

    init {
        id = View.generateViewId()
        isClickable = true // taps inside don't close the panel
    }

    /** Redraws on the views already there, so a list keeps its place. */
    fun show(views: RemoteViews) {
        val old = shown
        if (old != null && runCatching { views.reapply(context, old) }.isSuccess) return
        removeAllViews()
        shown = views.apply(context, this).also { addView(it) }
    }
}
