package com.jono.todoistwidget

import android.app.BroadcastOptions
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * The daily check-in: once a day, look through your lists ([ReviewActivity]) and say they're up to date.
 * It's an item on Flick's habit bar (docs/ZONES.md in the Flick repo). The day ends at midnight, as Todoist's does.
 */
object Review {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("review", Context.MODE_PRIVATE)

    /** When it was done today, or null if it still has to be. */
    fun doneAt(ctx: Context): Long? = prefs(ctx).getLong("at", 0L).takeIf {
        it > 0 && Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() == LocalDate.now()
    }

    fun setDone(ctx: Context, done: Boolean) {
        prefs(ctx).edit().putLong("at", if (done) System.currentTimeMillis() else 0L).apply()
        send(ctx)
    }

    /** The widget picked for the [PERSONAL] or [WORK] half, or -1 to choose by name. */
    fun pick(ctx: Context, half: String): Int = prefs(ctx).getInt("pick_$half", -1)
    fun setPick(ctx: Context, half: String, id: Int) = prefs(ctx).edit().putInt("pick_$half", id).apply()

    const val PERSONAL = "personal"
    const val WORK = "work"

    private fun json(ctx: Context): String {
        val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val item = JSONObject()
            .put("key", "checkin").put("label", "Todoist check-in").put("glyph", "☑").put("app", TapActivity.TODOIST_PKG)
            .put("done", doneAt(ctx) != null).put("until", midnight).put("flap", true)
            .put("text", "Reviewed").put("todo", "Check in")
        return JSONObject().put("v", 1).put("items", JSONArray().put(item)).toString()
    }

    /** Tells Flick how today stands. Only that: no tasks. */
    fun send(ctx: Context) {
        if (Build.VERSION.SDK_INT < 34) return // Flick can't tell who sent it before 14
        runCatching {
            ctx.sendBroadcast(
                Intent("com.jono.flick.action.HABITS").setPackage("com.jono.flick").putExtra("json", json(ctx)), null,
                BroadcastOptions.makeBasic().setShareIdentityEnabled(true).toBundle(),
            )
        }
    }
}

/** Flick asks how today stands. */
class HabitRequestReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) = Review.send(ctx)
}
