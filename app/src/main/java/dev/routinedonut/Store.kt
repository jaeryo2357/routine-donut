package dev.routinedonut

import dev.routinedonut.domain.model.*

import android.content.Context
import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

private fun JSONArray.items() = (0 until length()).map { getString(it) }

private fun JSONArray.dates() = items().map(LocalDate::parse).toSet()

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("routine", Context.MODE_PRIVATE)

    fun observe(onChange: (List<Plan>) -> Unit): () -> Unit {
        val listener =
            android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == "plans") onChange(load())
            }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    fun load(): List<Plan> {
        val array = JSONArray(prefs.getString("plans", "[]")!!)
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
                    everyOtherWeek = optBoolean("everyOtherWeek", false),
                    anchor = LocalDate.parse(optString("anchor", getString("first"))),
                )
            }
        }
    }

    fun save(plans: List<Plan>) {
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
                    put("everyOtherWeek", p.everyOtherWeek)
                    put("anchor", p.anchor.toString())
                    put("completed", JSONArray(p.completed.map { it.toString() }))
                    put("except", JSONArray(p.except.map { it.toString() }))
                }
            )
        }
        prefs.edit().putString("plans", array.toString()).apply()
    }
}
