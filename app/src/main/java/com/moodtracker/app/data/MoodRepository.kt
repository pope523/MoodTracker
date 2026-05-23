package com.moodtracker.app.data

import com.moodtracker.app.data.local.MoodDatabase
import com.moodtracker.app.data.local.MoodEntry
import com.moodtracker.app.data.remote.MoodApiService
import kotlinx.coroutines.flow.Flow

class MoodRepository(
    private val database: MoodDatabase,
    private val apiService: MoodApiService
) {
    private val dao = database.moodEntryDao()

    val recentEntries: Flow<List<MoodEntry>> = dao.getRecentEntries()

    /**
     * Saves the entry locally, then attempts to sync to HA.
     * If sync fails, the entry stays unsynced for later retry.
     */
    suspend fun saveMoodEntry(transcript: String): MoodEntry {
        val entry = MoodEntry(voiceTranscript = transcript)
        val id = dao.insert(entry)
        val saved = entry.copy(id = id)

        // Attempt sync immediately
        val synced = apiService.postMoodEntry(saved)
        if (synced) {
            dao.markSynced(id)
        }

        return saved.copy(synced = synced)
    }

    /**
     * Retries syncing all unsynced entries.
     * Called by WorkManager periodic task.
     */
    suspend fun syncPendingEntries(): Int {
        val unsynced = dao.getUnsyncedEntries()
        var syncedCount = 0
        for (entry in unsynced) {
            if (apiService.postMoodEntry(entry)) {
                dao.markSynced(entry.id)
                syncedCount++
            }
        }
        return syncedCount
    }
}
