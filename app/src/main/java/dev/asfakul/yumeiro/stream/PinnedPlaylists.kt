package dev.asfakul.yumeiro.stream

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object PinnedPlaylists {
    const val MAX = 5
    private const val KEY = "pinned"
    private var prefs: SharedPreferences? = null
    private val _pins = MutableStateFlow<List<String>>(emptyList())
    val pins: StateFlow<List<String>> = _pins.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(dev.asfakul.yumeiro.profiles.Profiles.prefsName(context, "pinned_playlists"), Context.MODE_PRIVATE).also { prefs = it }
        _pins.value = p.getString(KEY, null)?.split(",")?.filter { it.isNotBlank() }?.distinct()?.take(MAX) ?: emptyList()
    }

    fun toggle(context: Context, id: String): Boolean {
        init(context)
        val cur = _pins.value
        val next = if (id in cur) cur - id else if (cur.size < MAX) cur + id else return false
        _pins.value = next
        prefs?.edit()?.putString(KEY, next.joinToString(","))?.apply()
        return true
    }

    fun pinnedFirst(ids: List<String>, pins: List<String>): List<String> {
        val pinSet = pins.toSet()
        return pins.filter { it in ids } + ids.filter { it !in pinSet }
    }

    internal fun resetForTests() { prefs = null; _pins.value = emptyList() }
}
