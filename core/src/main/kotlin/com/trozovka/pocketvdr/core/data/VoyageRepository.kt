package com.trozovka.pocketvdr.core.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

/** Thin wrapper over the three DAOs -- the review/list screens' single point of DB access. */
class VoyageRepository(context: Context) {
    private val database = PocketVdrDatabase.getInstance(context)

    fun observeVoyages(): Flow<List<VoyageEntity>> = database.voyageDao().observeAll()

    suspend fun getVoyage(voyageId: Long): VoyageEntity? = database.voyageDao().getById(voyageId)

    fun observeFixesForVoyage(voyageId: Long): Flow<List<FixEntity>> =
        database.fixDao().observeForVoyage(voyageId)

    fun observeFlagsForVoyage(voyageId: Long): Flow<List<FlagEventEntity>> =
        database.flagEventDao().observeForVoyage(voyageId)

    suspend fun fixCountForVoyage(voyageId: Long): Int = database.fixDao().countForVoyage(voyageId)

    suspend fun flagCountForVoyage(voyageId: Long): Int = database.flagEventDao().countForVoyage(voyageId)

    suspend fun updateFlagNote(flagId: Long, note: String) {
        database.flagEventDao().updateNote(flagId, note.takeIf { it.isNotBlank() })
    }

    suspend fun deleteVoyage(voyage: VoyageEntity) {
        database.voyageDao().delete(voyage)
    }

    // ---- the record by day (all recordings together)

    fun observeDays(offsetMillis: Long): Flow<List<DaySummary>> = database.fixDao().observeDays(offsetMillis)

    suspend fun fixesInRange(fromMillis: Long, toMillis: Long): List<FixEntity> = database.fixDao().getInRange(fromMillis, toMillis)

    suspend fun fixCountInRange(fromMillis: Long, toMillis: Long): Int = database.fixDao().countInRange(fromMillis, toMillis)

    suspend fun flagsInRange(fromMillis: Long, toMillis: Long): List<FlagEventEntity> = database.flagEventDao().getInRange(fromMillis, toMillis)

    suspend fun firstFixMillis(): Long? = database.fixDao().firstMillis()

    suspend fun deleteRange(fromMillis: Long, toMillis: Long) {
        database.fixDao().deleteInRange(fromMillis, toMillis)
        database.flagEventDao().deleteInRange(fromMillis, toMillis)
    }

    /** Positions and marked incidents older than [cutoffMillis] are removed (the "Keep" setting). */
    suspend fun deleteOlderThan(cutoffMillis: Long) {
        database.fixDao().deleteOlderThan(cutoffMillis)
        database.flagEventDao().deleteOlderThan(cutoffMillis)
    }

    /** Clears the phone: every position and incident, and every finished recording. A recording in progress goes on. */
    suspend fun deleteEverything() {
        database.fixDao().deleteAll()
        database.flagEventDao().deleteAll()
        database.voyageDao().deleteEnded()
    }
}
