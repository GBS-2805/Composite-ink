package com.example.inkstudio.data

import android.content.Context

/** Local, show-once state for the phone first-run guide. */
object GuidePrefs {
    private const val PREFS = "ink-prefs"
    // Stage 11 bumps this key so the rebuilt coach shows once more. Keep one key here.
    private const val KEY = "mobile_guide_v1"

    fun isDone(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun markDone(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY, true)
            .apply()
    }

    /** Settings > Help > First-run guide: clears the show-once key so the guide shows again. */
    fun reset(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY, false)
            .apply()
    }
}
