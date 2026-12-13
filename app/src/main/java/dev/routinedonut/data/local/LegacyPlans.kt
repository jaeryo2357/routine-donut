package dev.routinedonut.data.local

import android.content.Context
import dev.routinedonut.domain.model.*
import java.time.LocalDate
import org.json.JSONArray

private fun JSONArray.items() = (0 until length()).map { get(it).toString() }

private fun JSONArray.dates() = items().map(LocalDate::parse).toSet()

class LegacyPlans(context: Context) {
    private val prefs = context.getSharedPreferences("routine", Context.MODE_PRIVATE)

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
}
