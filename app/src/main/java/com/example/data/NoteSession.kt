package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "note_sessions")
data class NoteSession(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val fileName: String,
  val title: String,
  val dateCreated: Long,
  val content: String,
  val audioPath: String?,
  val durationSeconds: Int,
  val language: String
) : Serializable
