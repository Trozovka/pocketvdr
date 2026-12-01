package com.trozovka.pocketvdr.core.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FixDao {
    @Insert
    suspend fun insertAll(fixes: List<FixEntity>)

    @Query("SELECT * FROM fixes WHERE voyageId = :voyageId ORDER BY timestampMillis ASC")
    fun observeForVoyage(voyageId: Long): Flow<List<FixEntity>>

    @Query(
        "SELECT * FROM fixes WHERE voyageId = :voyageId AND timestampMillis BETWEEN :fromMillis AND :toMillis " +
            "ORDER BY timestampMillis ASC",
    )
    suspend fun getForVoyageInRange(voyageId: Long, fromMillis: Long, toMillis: Long): List<FixEntity>

    @Query("SELECT COUNT(*) FROM fixes WHERE voyageId = :voyageId")
    suspend fun countForVoyage(voyageId: Long): Int

    @Query("SELECT * FROM fixes WHERE voyageId = :voyageId ORDER BY timestampMillis DESC LIMIT 1")
    suspend fun latestForVoyage(voyageId: Long): FixEntity?

    /** One row per calendar day that has positions. [offsetMillis] = the phone's time zone offset, so a "day" is the day on the phone's clock. */
    @Query(
        "SELECT (timestampMillis + :offsetMillis) / 86400000 AS day, COUNT(*) AS count, " +
            "MIN(timestampMillis) AS firstMillis, MAX(timestampMillis) AS lastMillis " +
            "FROM fixes GROUP BY day ORDER BY day DESC",
    )
    fun observeDays(offsetMillis: Long): Flow<List<DaySummary>>

    @Query("SELECT * FROM fixes WHERE timestampMillis BETWEEN :fromMillis AND :toMillis ORDER BY timestampMillis ASC")
    suspend fun getInRange(fromMillis: Long, toMillis: Long): List<FixEntity>

    @Query("SELECT COUNT(*) FROM fixes WHERE timestampMillis BETWEEN :fromMillis AND :toMillis")
    suspend fun countInRange(fromMillis: Long, toMillis: Long): Int

    @Query("DELETE FROM fixes WHERE timestampMillis BETWEEN :fromMillis AND :toMillis")
    suspend fun deleteInRange(fromMillis: Long, toMillis: Long)

    @Query("DELETE FROM fixes WHERE timestampMillis < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM fixes")
    suspend fun deleteAll()

    @Query("SELECT MIN(timestampMillis) FROM fixes")
    suspend fun firstMillis(): Long?

    @Query("SELECT COUNT(*) FROM fixes")
    suspend fun countAll(): Int
}

/** A recorded day: [day] counts days since 1970 on the phone's clock. */
data class DaySummary(val day: Long, val count: Int, val firstMillis: Long, val lastMillis: Long)
