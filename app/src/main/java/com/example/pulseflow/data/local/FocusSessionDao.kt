package com.example.pulseflow.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {
  @Query("SELECT * FROM focus_sessions ORDER BY endedAtMillis DESC")
  fun observeAllSessions(): Flow<List<FocusSessionEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSession(session: FocusSessionEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSessions(sessions: List<FocusSessionEntity>)

  @Query("DELETE FROM focus_sessions")
  suspend fun deleteAllSessions()
}
