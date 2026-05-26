package com.example.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Query("SELECT * FROM session_logs ORDER BY timestamp DESC")
    fun getAllSessions(): Flow<List<SessionLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(log: SessionLog): Long

    @Query("DELETE FROM session_logs")
    suspend fun clearAllSessions()
}
