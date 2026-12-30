package com.jono.todoistwidget

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.format.DateFormat
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Date
import kotlin.math.min

/**
 * What's under the flap on Flick's bar: the placed widgets side by side, and a button that says today's
 * check-in is done. It stays open behind Todoist, so you come back to it after changing something there;
 * closing it without the button leaves the check-in to do. Tap outside to close.
 */
class ReviewActivity : Activity() {
    private lateinit var lists: LinearLayout
    private lateinit var button: TextView
    private val frames = LinkedHashMap<Int, WidgetFrame>()
    private val redraw: () -> Unit = { runOnUiThread { render() } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dm = resources.displayMetrics
        val width = min(dm.widthPixels - dp(16), dp(720))
        val height = min(dm.heightPixels - dp(140), dp(640))

        lists = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        button = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 16f
            setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL))
            setPadding(dp(16), 0, dp(16), 0)
            setOnClickListener { press() }
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            addView(lists, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(button, LinearLayout.LayoutParams(-1, dp(56)).apply { topMargin = dp(GAP) })
        }
        setContentView(
            FrameLayout(this).apply {
                setOnClickListener { finish() }
                addView(column, FrameLayout.LayoutParams(width, height, Gravity.CENTER))
            },
        )
    }

    override fun onStart() {
        super.onStart()
        WidgetRenderer.listeners.add(redraw)
        render()
        Sync.refresh(this) // also on the way back from Todoist
    }

    override fun onStop() {
        WidgetRenderer.listeners.remove(redraw)
        super.onStop()
    }

    private fun press() {
        val done = Review.doneAt(this) != null
        Review.setDone(this, !done)
        if (done) render() else finish()
    }

    private fun render() {
        if (isFinishing) return
        val ids = WidgetRenderer.reviewIds(this)
        if (ids != frames.keys.toList() || lists.childCount == 0) place(ids)
        frames.forEach { (id, f) -> f.show(WidgetRenderer.buildReview(this, id, alone = ids.size == 1)) }

        val at = Review.doneAt(this)
        button.text = if (at == null) "Reviewed and updated for today"
        else "✓ Reviewed at ${DateFormat.getTimeFormat(this).format(Date(at))}  ·  Undo"
        button.setTextColor(getColor(if (at == null) R.color.widget_bg else R.color.widget_text))
        button.background = GradientDrawable().apply {
            cornerRadius = dp(28).toFloat()
            setColor(getColor(if (at == null) R.color.accent_text else R.color.widget_bg))
        }
    }

    /** Two beside each other; more go under them. */
    private fun place(ids: List<Int>) {
        frames.clear()
        lists.removeAllViews()
        if (ids.isEmpty()) {
            lists.addView(
                TextView(this).apply {
                    text = "Put a Todoist widget on your home screen and it shows up here. Tap for settings."
                    gravity = Gravity.CENTER
                    textSize = 15f
                    setTextColor(getColor(R.color.widget_text))
                    setBackgroundResource(R.drawable.widget_bg)
                    setPadding(dp(24), dp(24), dp(24), dp(24))
                    setOnClickListener { startActivity(Intent(this@ReviewActivity, MainActivity::class.java)) }
                },
                LinearLayout.LayoutParams(-1, -1),
            )
            return
        }
        ids.chunked(2).forEachIndexed { r, pair ->
            val row = LinearLayout(this)
            pair.forEachIndexed { k, id ->
                val f = WidgetFrame(this)
                frames[id] = f
                row.addView(f, LinearLayout.LayoutParams(0, -1, 1f).apply { if (k > 0) marginStart = dp(GAP) })
            }
            lists.addView(row, LinearLayout.LayoutParams(-1, 0, 1f).apply { if (r > 0) topMargin = dp(GAP) })
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private companion object {
        const val GAP = 8
    }
}
