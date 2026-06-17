package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NoteSessionRepository(
  private val context: Context,
  private val noteSessionDao: NoteSessionDao
) {
  val allSessions: Flow<List<NoteSession>> = noteSessionDao.getAllSessions()

  private val notesFolder: File
    get() = File(context.filesDir, "LiveNotes").apply {
      if (!exists()) {
        mkdirs()
      }
    }

  suspend fun getSessionById(id: Int): NoteSession? = withContext(Dispatchers.IO) {
    noteSessionDao.getSessionById(id)
  }

  suspend fun saveSession(
    title: String,
    content: String,
    audioPath: String?,
    durationSeconds: Int,
    language: String
  ): NoteSession = withContext(Dispatchers.IO) {
    val timeFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    val timestamp = System.currentTimeMillis()
    val dateStr = timeFormat.format(Date(timestamp))
    val fileName = "DOC_$dateStr.txt"

    // 1. Save to physical text file in the LiveNotes folder
    val textFile = File(notesFolder, fileName)
    textFile.writeText(content)

    // 2. Insert metadata into Room database
    val session = NoteSession(
      fileName = fileName,
      title = title.ifBlank { "Lecture $dateStr" },
      dateCreated = timestamp,
      content = content,
      audioPath = audioPath,
      durationSeconds = durationSeconds,
      language = language
    )

    val insertedId = noteSessionDao.insertSession(session)
    session.copy(id = insertedId.toInt())
  }

  suspend fun updateSessionContent(session: NoteSession, newContent: String) = withContext(Dispatchers.IO) {
    // 1. Update physical file
    val textFile = File(notesFolder, session.fileName)
    textFile.writeText(newContent)

    // 2. Update database
    val updatedSession = session.copy(content = newContent)
    noteSessionDao.updateSession(updatedSession)
  }

  suspend fun deleteSession(session: NoteSession) = withContext(Dispatchers.IO) {
    // 1. Delete physical text file
    val textFile = File(notesFolder, session.fileName)
    if (textFile.exists()) {
      textFile.delete()
    }

    // 2. Delete audio file if it exists
    session.audioPath?.let { path ->
      val audioFile = File(path)
      if (audioFile.exists()) {
        audioFile.delete()
      }
    }

    // 3. Delete database record
    noteSessionDao.deleteSession(session)
  }

  fun getNotesFolderPath(): String {
    return notesFolder.absolutePath
  }
}
