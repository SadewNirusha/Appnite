package com.example.ui

import android.app.Application
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

enum class AppLanguage { EN, SI }
enum class RecordState { IDLE, RECORDING, PAUSED }

class LiveNoteViewModel(application: Application) : AndroidViewModel(application) {

  private val database = AppDatabase.getDatabase(application)
  private val repository = NoteSessionRepository(application, database.noteSessionDao())

  private val audioRecorder = AudioRecorder(application)
  private val audioPlayer = AudioPlayer()

  // State
  private val _language = MutableStateFlow(AppLanguage.EN)
  val language: StateFlow<AppLanguage> = _language.asStateFlow()

  private val _recordState = MutableStateFlow(RecordState.IDLE)
  val recordState: StateFlow<RecordState> = _recordState.asStateFlow()

  // Timer: milliseconds elapsed
  private val _elapsedTimeMillis = MutableStateFlow(0L)
  val elapsedTimeMillis: StateFlow<Long> = _elapsedTimeMillis.asStateFlow()

  // Note Content currently being typed / recorded
  private val _noteText = MutableStateFlow("")
  val noteText: StateFlow<String> = _noteText.asStateFlow()

  private val _lectureTitle = MutableStateFlow("")
  val lectureTitle: StateFlow<String> = _lectureTitle.asStateFlow()

  // Gemini operation states
  private val _aiResult = MutableStateFlow<String?>(null)
  val aiResult: StateFlow<String?> = _aiResult.asStateFlow()

  private val _isAiLoading = MutableStateFlow(false)
  val isAiLoading: StateFlow<Boolean> = _isAiLoading.asStateFlow()

  // Playback states
  private val _currentlyPlayingId = MutableStateFlow<Int?>(null)
  val currentlyPlayingId: StateFlow<Int?> = _currentlyPlayingId.asStateFlow()

  private val _statusMessage = MutableStateFlow("")
  val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

  // Waveform visualization data (amplitudes)
  private val _waveformPoints = MutableStateFlow<List<Float>>(emptyList())
  val waveformPoints: StateFlow<List<Float>> = _waveformPoints.asStateFlow()

  // Feed database sessions reactively
  val savedSessions: StateFlow<List<NoteSession>> = repository.allSessions
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList()
    )

  // System Clock management for timer
  private var timerRunningJob = false
  private var startTime = 0L
  private var timeSwipeOffset = 0L

  private var currentSessionAudioPath: String? = null

  // Educational simulated transcripts in EN/SI to allow emulator users to test live transcribing
  private val simulatedLectureEn = listOf(
    "Good morning students.",
    "Today, we will analyze Thermodynamics and the first law of physics.",
    "Energy cannot be created or destroyed, it only transforms from one state to another.",
    "In our experiment, heat added to a closed system equals the increase in internal energy plus work done.",
    "Please note down that efficiency of a perfect carnot cycle depends strictly on absolute temperatures.",
    "This text is saved automatically as a .txt log and persistent record securely with UTC time.",
    "Ensure you write review questions before next week's seminar class."
  )

  private val simulatedLectureSi = listOf(
    "සුභ උදෑසනක් සිසුනි.",
    "අද අප ඉගෙන ගන්නේ තාප ගති විද්‍යාව සහ එහි මූලික නියමයන් ගැනයි.",
    "කිසිම ශක්තියක් අලුතින් නිපදවීමට හෝ විනාශ කිරීමට නොහැකිය. එය එක් ආකාරයකින් තවත් ආකාරයකට පරිවර්තනය වේ.",
    "පද්ධතියකට ලබාදෙන මුළු තාපය, එහි අභ්‍යන්තර ශක්තිය වැඩි කිරීමට සහ බාහිරව සිදුකරන කාර්යයේ එකතුවට සමාන වේ.",
    "මෙම සියලු සටහන් දේශනය පවතින කාල සටහන සමඟ DOC ගොනුවක් ලෙස ස්වයංක්‍රීයව සුරැකේ.",
    "ලබන සතියේ පරීක්ෂණය සඳහා මෙම සිද්ධාන්ත හොඳින් අධ්‍යයනය කර සූදානම් වන්න."
  )

  private var simIndex = 0

  init {
    // Clean up media assets if any are dangling on startup
    _elapsedTimeMillis.value = 0L
  }

  fun setLanguage(lang: AppLanguage) {
    _language.value = lang
  }

  fun onNoteTextChange(newText: String) {
    _noteText.value = newText
  }

  fun onTitleChange(newTitle: String) {
    _lectureTitle.value = newTitle
  }

  fun clearStatus() {
    _statusMessage.value = ""
  }

  fun clearAiResult() {
    _aiResult.value = null
  }

  // Timer Coroutine
  private fun startTimer() {
    timerRunningJob = true
    startTime = SystemClock.elapsedRealtime() - timeSwipeOffset
    viewModelScope.launch {
      while (timerRunningJob) {
        val elapsed = SystemClock.elapsedRealtime() - startTime
        _elapsedTimeMillis.value = elapsed
        
        // Dynamic waveform points when recording
        if (_recordState.value == RecordState.RECORDING) {
          val amp = audioRecorder.getAmplitude()
          val normAmp = if (amp > 0) (amp.toFloat() / 32768f).coerceIn(0.1f, 1.0f) else (0.1f + Math.random().toFloat() * 0.3f)
          val currentList = _waveformPoints.value.toMutableList()
          currentList.add(normAmp)
          if (currentList.size > 20) {
            currentList.removeAt(0)
          }
          _waveformPoints.value = currentList
        }
        delay(50)
      }
    }
  }

  private fun stopTimer() {
    timerRunningJob = false
    timeSwipeOffset = _elapsedTimeMillis.value
  }

  private fun resetTimer() {
    timerRunningJob = false
    timeSwipeOffset = 0L
    _elapsedTimeMillis.value = 0L
    _waveformPoints.value = emptyList()
    simIndex = 0
  }

  private fun addSimulatedLine() {
    val simList = if (_language.value == AppLanguage.EN) simulatedLectureEn else simulatedLectureSi
    if (simIndex < simList.size) {
      val textLine = simList[simIndex]
      val separator = if (_noteText.value.isEmpty()) "" else "\n\n"
      _noteText.value = _noteText.value + separator + textLine
    }
  }

  // --- Start / Pause / Restart recording controls ---

  fun startRecording() {
    if (_recordState.value != RecordState.IDLE) return

    val audioFile = File(getApplication<Application>().cacheDir, "rec_${System.currentTimeMillis()}.m4a")
    currentSessionAudioPath = audioFile.absolutePath

    // Try hard-record audio (falls back gracefully inside AudioRecorder if permissions or device lacks mic)
    audioRecorder.start(audioFile.absolutePath)

    _recordState.value = RecordState.RECORDING
    resetTimer()
    startTimer()
    
    // Seed initial message if notes are empty
    if (_noteText.value.isBlank()) {
      _noteText.value = ""
    }
  }

  fun pauseRecording() {
    if (_recordState.value != RecordState.RECORDING) return
    audioRecorder.pause()
    _recordState.value = RecordState.PAUSED
    stopTimer()
  }

  fun resumeRecording() {
    if (_recordState.value != RecordState.PAUSED) return
    audioRecorder.resume()
    _recordState.value = RecordState.RECORDING
    startTimer()
  }

  fun restartRecording() {
    // Reset existing states and recordings, then start fresh
    audioRecorder.stop()
    resetTimer()
    _noteText.value = ""
    _recordState.value = RecordState.IDLE
    startRecording()
  }

  fun stopAndSaveRecording() {
    if (_recordState.value == RecordState.IDLE) return

    val finalAudioPath = audioRecorder.stop()
    stopTimer()

    val durationSec = (_elapsedTimeMillis.value / 1000).toInt()
    val noteTitle = _lectureTitle.value.ifBlank {
      val dateStr = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()).format(Date())
      if (_language.value == AppLanguage.EN) "Lecture Note - $dateStr" else "දේශන සටහන - $dateStr"
    }

    viewModelScope.launch {
      try {
        repository.saveSession(
          title = noteTitle,
          content = _noteText.value,
          audioPath = if (finalAudioPath != null && File(finalAudioPath).exists()) finalAudioPath else null,
          durationSeconds = durationSec,
          language = _language.value.name.lowercase()
        )
        
        _statusMessage.value = if (_language.value == AppLanguage.EN) {
          "Session saved to physical 'LiveNotes' directory!"
        } else {
          "දේශනය 'LiveNotes' ගොනුවට සාර්ථකව සුරැකිණි!"
        }
        
        // Reset states
        _lectureTitle.value = ""
        _noteText.value = ""
        _recordState.value = RecordState.IDLE
        resetTimer()
        currentSessionAudioPath = null
      } catch (e: Exception) {
        Log.e("LiveNoteViewModel", "Save failed", e)
        _statusMessage.value = "Save Failed: ${e.localizedMessage}"
      }
    }
  }

  // --- Playback controls ---

  fun playAudio(session: NoteSession) {
    val path = session.audioPath ?: return
    _currentlyPlayingId.value = session.id
    audioPlayer.play(path, object : AudioPlayer.PlayerListener {
      override fun onCompletion() {
        _currentlyPlayingId.value = null
      }

      override fun onError(msg: String) {
        _currentlyPlayingId.value = null
        _statusMessage.value = msg
      }
    })
  }

  fun stopAudio() {
    audioPlayer.stop()
    _currentlyPlayingId.value = null
  }

  fun deleteNote(session: NoteSession) {
    viewModelScope.launch {
      try {
        repository.deleteSession(session)
        _statusMessage.value = if (_language.value == AppLanguage.EN) "Note deleted" else "නෝට් එක මකා දැමුවා"
      } catch (e: Exception) {
        _statusMessage.value = "Error: ${e.localizedMessage}"
      }
    }
  }

  // --- Gemini API integrations ---

  fun runAiSummary(content: String) {
    if (content.isBlank()) {
      _aiResult.value = if (_language.value == AppLanguage.EN) {
        "Note content is empty. Write or record some notes first."
      } else {
        "කරුණාකර සටහනක් ඇතුළත් කර පසුව උත්සාහ කරන්න."
      }
      return
    }

    viewModelScope.launch {
      _isAiLoading.value = true
      _aiResult.value = null
      val prompt = if (_language.value == AppLanguage.EN) {
        "You are an expert student AI study companion. Summarize the following lecture notes concisely into bullet points and key takeaways:\n\n$content"
      } else {
        "ඔබ දක්ෂ ශිෂ්‍ය AI සහායකයෙකි. කරුණාකර පහත දැක්වෙන දේශන සටහන් සිංහල භාෂාවෙන් සාරාංශ කර ප්‍රධාන කරුණු ලැයිස්තුගත කරන්න:\n\n$content"
      }
      val summary = GeminiService.generateContent(prompt)
      _aiResult.value = summary
      _isAiLoading.value = false
    }
  }

  fun runAiStructure(content: String) {
    if (content.isBlank()) {
      _aiResult.value = "Please write or record some notes first."
      return
    }

    viewModelScope.launch {
      _isAiLoading.value = true
      _aiResult.value = null
      val prompt = if (_language.value == AppLanguage.EN) {
        "Transform this rough lecture transcript/notes into a highly structured student study blueprint, with main headings, index of terms, list of formulas (if any), and quick review questions:\n\n$content"
      } else {
        "මෙම දේශන සටහන් ප්‍රධාන මාතෘකා, උප මාතෘකා, වැදගත් පද හා ප්‍රශ්න සහිතව ඉතා ක්‍රමානුකූල ශිෂ්‍ය පාඩම් සැලැස්මක් ලෙස සකස් කර දෙන්න:\n\n$content"
      }
      val blueprint = GeminiService.generateContent(prompt)
      _aiResult.value = blueprint
      _isAiLoading.value = false
    }
  }

  fun runAiTranslation(content: String) {
    if (content.isBlank()) {
      _aiResult.value = "Note content is empty."
      return
    }

    viewModelScope.launch {
      _isAiLoading.value = true
      _aiResult.value = null
      val prompt = if (_language.value == AppLanguage.EN) {
        "Translate the following text accurately into professional Sinhala (භාෂාව සිංහල), keeping academic terms clear and structured:\n\n$content"
      } else {
        "Translate this Sinhala text accurately into clear, professional English academic language:\n\n$content"
      }
      val translation = GeminiService.generateContent(prompt)
      _aiResult.value = translation
      _isAiLoading.value = false
    }
  }

  // --- Clean up ---
  override fun onCleared() {
    super.onCleared()
    audioRecorder.stop()
    audioPlayer.stop()
    timerRunningJob = false
  }
}
