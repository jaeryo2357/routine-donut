package dev.routinedonut

import android.content.Context
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

private fun JSONArray.items() = (0 until length()).map { getString(it) }

private fun JSONArray.dates() = items().map(LocalDate::parse).toSet()

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("routine", Context.MODE_PRIVATE)

    fun load(key: String = "plans"): List<Plan> {
        val array = JSONArray(prefs.getString(key, "[]")!!)
        return (0 until array.length()).map { i ->
            with(array.getJSONObject(i)) {
                Plan(
                    getString("title"),
                    LocalDate.parse(getString("first")),
                    getInt("start"),
                    getInt("end"),
                    getInt("color"),
                    getJSONArray("days").items().map(String::toInt).toSet(),
                    getString("id"),
                    getJSONArray("completed").dates(),
                    getJSONArray("except").dates(),
                )
            }
        }
    }

    fun save(plans: List<Plan>, key: String = "plans") {
        val array = JSONArray()
        plans.forEach { p ->
            array.put(
                JSONObject().apply {
                    put("title", p.title)
                    put("first", p.first.toString())
                    put("start", p.start)
                    put("end", p.end)
                    put("id", p.id)
                    put("color", p.color)
                    put("days", JSONArray(p.days))
                    put("completed", JSONArray(p.completed.map { it.toString() }))
                    put("except", JSONArray(p.except.map { it.toString() }))
                }
            )
        }
        prefs.edit().putString(key, array.toString()).apply()
    }

    fun templates() = prefs.all.keys.filter { it.startsWith("template:") }.sorted()

    fun remove(key: String) = prefs.edit().remove(key).apply()
}
