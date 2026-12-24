package ir.darsnegar.ai.motion

import android.content.Context
import org.json.JSONArray

data class MotionItem(val id: String, val group: String, val name: String, val source: String)

object MotionLibrary {
    val groups = listOf("lemo", "three", "pixel")
    fun groupName(group: String) = when (group) {
        "lemo" -> "Lemo Opuscar"
        "three" -> "Three.js"
        else -> "SMH Pixel"
    }
    @Volatile private var catalog: List<MotionItem>? = null
    fun all(context: Context): List<MotionItem> = catalog ?: synchronized(this) {
        catalog ?: run {
            val json = context.assets.open("motion_catalog.json").bufferedReader().use { JSONArray(it.readText()) }
            (0 until json.length()).map { index ->
                val item = json.getJSONObject(index)
                MotionItem(item.getString("id"), item.getString("group"), item.getString("name"), item.getString("source"))
            }.also { catalog = it }
        }
    }
    private fun prefs(context: Context) = context.getSharedPreferences("motion_library", Context.MODE_PRIVATE)
    fun saved(context: Context): List<MotionItem> {
        val items = all(context)
        val defaults = groups.flatMap { group -> items.filter { it.group == group }.take(50) }.map { it.id }.toSet()
        val added = prefs(context).getStringSet("added", emptySet()).orEmpty()
        return items.filter { it.id in defaults || it.id in added }
    }
    fun add(context: Context, id: String) {
        val added = prefs(context).getStringSet("added", emptySet()).orEmpty().toMutableSet()
        added.add(id)
        prefs(context).edit().putStringSet("added", added).apply()
    }
}

