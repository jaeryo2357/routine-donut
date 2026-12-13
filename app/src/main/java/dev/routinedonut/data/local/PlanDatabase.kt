package dev.routinedonut.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class PlanEntity(
    @PrimaryKey val id: String,
    val position: Int,
    val title: String,
    val firstDay: Long,
    val start: Int,
    val end: Int,
    val color: Int,
    val weekdays: Int,
    val everyOtherWeek: Boolean,
    val anchor: Long,
)

@Entity(
    primaryKeys = ["planId", "day"],
    foreignKeys =
        [
            ForeignKey(
                entity = PlanEntity::class,
                parentColumns = ["id"],
                childColumns = ["planId"],
                onDelete = ForeignKey.CASCADE,
            )
        ],
)
data class OccurrenceEntity(
    val planId: String,
    val day: Long,
    val completed: Boolean,
    val skipped: Boolean,
)

@Entity data class ImportMarker(@PrimaryKey val source: String)

data class StoredPlan(
    @Embedded val plan: PlanEntity,
    @Relation(parentColumn = "id", entityColumn = "planId") val records: List<OccurrenceEntity>,
)

@Dao
interface PlanDao {
    @Transaction
    @Query("SELECT * FROM PlanEntity ORDER BY position")
    fun observe(): Flow<List<StoredPlan>>

    @Transaction
    @Query("SELECT * FROM PlanEntity ORDER BY position")
    suspend fun read(): List<StoredPlan>

    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun claim(marker: ImportMarker): Long

    @Upsert suspend fun save(plan: PlanEntity)

    @Delete suspend fun delete(plan: PlanEntity)

    @Upsert suspend fun saveRecord(record: OccurrenceEntity)

    @Delete suspend fun deleteRecord(record: OccurrenceEntity)
}

@Database(entities = [PlanEntity::class, OccurrenceEntity::class, ImportMarker::class], version = 1)
abstract class PlanDatabase : RoomDatabase() {
    abstract fun plans(): PlanDao
}
