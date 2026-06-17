package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteSessionDao {
  @Query("SELECT * FROM note_sessions ORDER BY dateCreated DESC")
  fun getAllSessions(): Flow<List<NoteSession>>

  @Query("SELECT * FROM note_sessions WHERE id = :id")
  suspend fun getSessionById(id: Int): NoteSession?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSession(session: NoteSession): Long

  @Update
  suspend fun updateSession(session: NoteSession)

  @Delete
  suspend fun deleteSession(session: NoteSession)

  @Query("DELETE FROM note_sessions WHERE id = :id")
  suspend fun deleteSessionById(id: Int)
}
