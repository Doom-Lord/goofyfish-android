package com.vikasdeswal.goofyfish

import android.content.Context
import androidx.core.content.edit

/** Small launcher state kept across app restarts: the last game played and where the grid was scrolled. */
class LauncherPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("launcher", Context.MODE_PRIVATE)

    var lastPlayed: String?
        get() = prefs.getString(KEY_LAST, null)
        set(value) = prefs.edit { putString(KEY_LAST, value) }

    val scrollIndex: Int get() = prefs.getInt(KEY_INDEX, 0)
    val scrollOffset: Int get() = prefs.getInt(KEY_OFFSET, 0)

    fun saveScroll(index: Int, offset: Int) = prefs.edit {
        putInt(KEY_INDEX, index)
        putInt(KEY_OFFSET, offset)
    }

    private companion object {
        const val KEY_LAST = "last_played"
        const val KEY_INDEX = "scroll_index"
        const val KEY_OFFSET = "scroll_offset"
    }
}
