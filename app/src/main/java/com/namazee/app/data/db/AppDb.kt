package com.namazee.app.data.db

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

/** One prayer row. source = CENTRAL (downloaded) or CUSTOM (user's own). Times are minutes after midnight, wall-clock. */
@Entity(tableName = "schedule_items", primaryKeys = ["source", "level", "startDate", "prayer"])
data class ScheduleItem(
    val source: String,
    val level: String,        // district | country | custom
    val startDate: String,    // yyyy-MM-dd
    val endDate: String,
    val prayer: String,       // Prayer.apiName
    val jamaat: Int,
    val silentStart: Int,
    val silentEnd: Int,
    val active: Boolean,
    val timezone: String      // IANA id, "" = device zone
)

@Entity(tableName = "missed_calls", indices = [Index(value = ["caller", "timeMillis"], unique = true)])
data class MissedCall(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val caller: String,
    val timeMillis: Long,
    val prayer: String,
    val sessionStart: Long
)

@Dao
abstract class ScheduleDao {
    @Query("SELECT * FROM schedule_items WHERE source = :source")
    abstract suspend fun bySource(source: String): List<ScheduleItem>

    @Query("SELECT COUNT(*) FROM schedule_items WHERE source = :source")
    abstract suspend fun count(source: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAll(items: List<ScheduleItem>)

    @Query("DELETE FROM schedule_items WHERE source = :source")
    abstract suspend fun deleteSource(source: String)

    @Transaction
    open suspend fun replaceSource(source: String, items: List<ScheduleItem>) {
        deleteSource(source); insertAll(items)
    }
}

@Dao
interface CallDao {
    @Query("SELECT * FROM missed_calls ORDER BY timeMillis DESC")
    fun all(): Flow<List<MissedCall>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(call: MissedCall)

    @Query("SELECT COUNT(*) FROM missed_calls WHERE sessionStart = :start")
    suspend fun countForSession(start: Long): Int

    @Query("DELETE FROM missed_calls")
    suspend fun clear()
}

@Database(entities = [ScheduleItem::class, MissedCall::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() {
    abstract fun schedule(): ScheduleDao
    abstract fun calls(): CallDao

    companion object {
        @Volatile private var inst: AppDb? = null
        fun get(ctx: Context): AppDb = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(ctx.applicationContext, AppDb::class.java, "namazee.db").build().also { inst = it }
        }
    }
}
