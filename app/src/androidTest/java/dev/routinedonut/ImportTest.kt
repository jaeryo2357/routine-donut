package dev.routinedonut

import android.content.Context
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import dev.routinedonut.data.local.*
import dev.routinedonut.data.repository.RoomPlanRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*

class ImportTest {
    private val context = InstrumentationRegistry.getInstrumentation().context
    private val prefs = context.getSharedPreferences("routine", Context.MODE_PRIVATE)
    private val db = Room.inMemoryDatabaseBuilder(context, PlanDatabase::class.java).build()
    private val repository = RoomPlanRepository(db, LegacyPlans(context))
    private val json =
        """[{"id":"a","title":"걷기","first":"2026-12-07","start":1380,"end":60,
        "color":1,"days":[1,7],"completed":["2026-12-07"],"except":["2026-12-14"]}]"""

    @After
    fun close() {
        db.close()
        prefs.edit().clear().commit()
    }

    @Test
    fun restoresLegacyDefaultsAndNeverResurrectsDeletedPlans() = runBlocking {
        prefs.edit().putString("plans", json).commit()
        val plan = repository.plans.first().single()
        Assert.assertEquals(plan.first, plan.anchor)
        Assert.assertFalse(plan.everyOtherWeek)
        Assert.assertEquals(setOf(1, 7), plan.days)
        Assert.assertEquals(setOf(plan.first), plan.completed)
        Assert.assertEquals(setOf(plan.first.plusWeeks(1)), plan.except)
        repository.update { emptyList() }
        Assert.assertTrue(RoomPlanRepository(db, LegacyPlans(context)).plans.first().isEmpty())
        Assert.assertEquals(json, prefs.getString("plans", null))
    }

    @Test
    fun retriesAfterMalformedJsonAndPreservesBiweeklyAnchor() = runBlocking {
        prefs.edit().putString("plans", "[{}]").commit()
        Assert.assertTrue(runCatching { repository.plans.first() }.isFailure)
        val anchor = LocalDate.parse("2026-11-23")
        val fixed = json.replace("{", """{"anchor":"$anchor","everyOtherWeek":true,""")
        prefs.edit().putString("plans", fixed).commit()
        val plan = repository.plans.first().single()
        Assert.assertTrue(plan.everyOtherWeek)
        Assert.assertEquals(anchor, plan.anchor)
    }
}
