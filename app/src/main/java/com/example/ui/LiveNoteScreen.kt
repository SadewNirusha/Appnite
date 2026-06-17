package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.text.TextStyle
import com.example.data.NoteSession
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.delay

class UIStrings(val lang: AppLanguage) {
  val title = if (lang == AppLanguage.EN) "LiveNote" else "ලයිව්නෝට්"
  val focusMode = if (lang == AppLanguage.EN) "Focus Mode Active" else "අවධානය යොමු කිරීමේ ක්‍රමය සක්‍රීයයි"
  val activeInfo = if (lang == AppLanguage.EN) "Notes capture while app is open" else "යෙදුම විවෘතව පවතින විට පමණක් පටිගත කෙරේ"
  val autoSaving = if (lang == AppLanguage.EN) "AUTO-SAVING" else "ස්වයංක්‍රීයව සුරැකේ"
  val textPlaceholder = if (lang == AppLanguage.EN) {
    "Start recording and type or edit your lecture notes here... You can capture keys points, and use Gemini AI tools below to summarize, translate, or design study blueprint guides!"
  } else {
    "පටිගත කිරීම ආරම්භ කර ඔබගේ දේශන සටහන් මෙතැන ලියන්න... ඔබට වැදගත් කරුණු සටහන් කර ගත හැකි අතර, සාරාංශයක් හෝ පරිවර්තනයක් ලබා ගැනීමට පහත ඇති Gemini AI මෙවලම් භාවිත කළ හැකිය!"
  }
  
  val filenameTitle = if (lang == AppLanguage.EN) "Filename:" else "ගොනු නාමය:"
  val lectureTitleLabel = if (lang == AppLanguage.EN) "Lecture Title:" else "දේශන මාතෘකාව:"
  val lectureTitlePlaceholder = if (lang == AppLanguage.EN) "e.g., Chemistry Module 3" else "උදා: රසායන විද්‍යාව පාඩම 3"
  
  val startBtn = if (lang == AppLanguage.EN) "Start Recording" else "පටිගත කිරීම අරඹන්න"
  val pauseBtn = if (lang == AppLanguage.EN) "Pause" else "විරාම කරන්න"
  val resumeBtn = if (lang == AppLanguage.EN) "Resume" else "නැවත අරඹන්න"
  val saveBtn = if (lang == AppLanguage.EN) "Save Notes" else "සටහන සුරකින්න"
  
  val aiSummaryBtn = if (lang == AppLanguage.EN) "AI lecture summary" else "AI දේශන සාරාංශය"
  val aiBlueprintBtn = if (lang == AppLanguage.EN) "AI Study Blueprint" else "AI පාඩම් සැලැස්ම"
  val aiTranslateBtn = if (lang == AppLanguage.EN) "Translate Note" else "නෝට් එක පරිවර්තනය කරන්න"
  
  val localFolderHeader = if (lang == AppLanguage.EN) "Saved Lecture Notes (.txt files)" else "සුරකින ලද දේශන සටහන් (.txt ගොනු)"
  val emptyNotes = if (lang == AppLanguage.EN) {
    "No saved notes yet. All logs are stored as .txt files in the LiveNotes directory."
  } else {
    "තවමත් සුරකින ලද සටහන් නොමැත. සියලුම ගොනු .txt ලෙස LiveNotes ෆෝල්ඩරයේ සුරැකේ."
  }
  val shareLbl = if (lang == AppLanguage.EN) "Share File" else "ගොනුව බෙදාගන්න"
  val deleteLbl = if (lang == AppLanguage.EN) "Delete" else "මකා දමන්න"
  val playRecLbl = if (lang == AppLanguage.EN) "Play Audio" else "පටිගත කිරීම අසන්න"
  val stopRecLbl = if (lang == AppLanguage.EN) "Stop Audio" else "නැවතීම"
  val durationLbl = if (lang == AppLanguage.EN) "Duration" else "කාලය"
  val secText = if (lang == AppLanguage.EN) "sec" else "තත්පර"
  
  val aiProcessing = if (lang == AppLanguage.EN) "Processing with Gemini AI..." else "Gemini AI සමඟ සකසමින් පවතී..."
  val aiResultTitle = if (lang == AppLanguage.EN) "Gemini Assistant Result" else "Gemini සහායක ප්‍රතිඵලය"
  val appendBtnText = if (lang == AppLanguage.EN) "Insert to Notes" else "සටහන්වලට ඇතුළත් කරන්න"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveNoteScreen(viewModel: LiveNoteViewModel = viewModel()) {
  val context = LocalContext.current
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
    onResult = { isGranted ->
      if (isGranted) {
        viewModel.startRecording()
      }
    }
  )
  val language by viewModel.language.collectAsState()
  val recordState by viewModel.recordState.collectAsState()
  val elapsedTimeMillis by viewModel.elapsedTimeMillis.collectAsState()
  val noteText by viewModel.noteText.collectAsState()
  val lectureTitle by viewModel.lectureTitle.collectAsState()
  val waveformPoints by viewModel.waveformPoints.collectAsState()
  
  val savedSessions by viewModel.savedSessions.collectAsState()
  val isAiLoading by viewModel.isAiLoading.collectAsState()
  val aiResult by viewModel.aiResult.collectAsState()
  val currentlyPlayingId by viewModel.currentlyPlayingId.collectAsState()
  val statusMessage by viewModel.statusMessage.collectAsState()

  val strings = remember(language) { UIStrings(language) }

  // Pulsing animation for the red LIVE bulb
  val infiniteTransition = rememberInfiniteTransition(label = "pulse")
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.3f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(
      animation = tween(850, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulseAlpha"
  )

  // Auto clean screen messages on a delay
  if (statusMessage.isNotBlank()) {
    LaunchedEffect(statusMessage) {
      delay(3500)
      viewModel.clearStatus()
    }
  }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = Color(0xFFFDFBFF) // BackgroundLight
  ) { innerPadding ->
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .verticalScroll(rememberScrollState())
    ) {
      // --- HEADER ---
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Column {
          Text(
            text = strings.title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF6750A4) // PurplePrimary
          )
          
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 2.dp)
          ) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .background(
                  color = Color(0xFFB3261E).copy(alpha = if (recordState == RecordState.RECORDING) pulseAlpha else 0.4f),
                  shape = CircleShape
                )
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "LIVE",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.5.sp,
              color = if (recordState == RecordState.RECORDING) Color(0xFFB3261E) else Color.Gray
            )
          }
        }

        // Language toggle
        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFFEADDFF)) // PurpleContainer
            .padding(3.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(18.dp))
              .background(if (language == AppLanguage.EN) Color(0xFF6750A4) else Color.Transparent)
              .clickable { viewModel.setLanguage(AppLanguage.EN) }
              .padding(horizontal = 14.dp, vertical = 5.dp)
              .testTag("language_toggle_en"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "EN",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = if (language == AppLanguage.EN) Color.White else Color(0xFF21005D)
            )
          }

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(18.dp))
              .background(if (language == AppLanguage.SI) Color(0xFF6750A4) else Color.Transparent)
              .clickable { viewModel.setLanguage(AppLanguage.SI) }
              .padding(horizontal = 14.dp, vertical = 5.dp)
              .testTag("language_toggle_si"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "සිං",
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold,
              color = if (language == AppLanguage.SI) Color.White else Color(0xFF21005D)
            )
          }
        }
      }

      // --- FOCUS MODE BANNER (Always on display since recording only works while app is open) ---
      Box(
        modifier = Modifier
          .padding(horizontal = 20.dp, vertical = 8.dp)
          .align(Alignment.CenterHorizontally)
          .border(1.dp, Color(0xFF79747E).copy(alpha = 0.2f), RoundedCornerShape(16.dp))
          .background(Color(0xFFF3F3F3), RoundedCornerShape(16.dp))
          .padding(horizontal = 16.dp, vertical = 8.dp)
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center
        ) {
          Icon(
            imageVector = Icons.Default.Info,
            contentDescription = "Focus",
            tint = Color(0xFF49454F),
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Column {
            Text(
              text = strings.focusMode,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF49454F),
              letterSpacing = 0.5.sp
            )
            Text(
              text = strings.activeInfo,
              fontSize = 9.sp,
              color = Color.Gray
            )
          }
        }
      }

      // --- MAIN NOTE EDITOR SECTION ---
      Card(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp, vertical = 12.dp)
          .border(1.dp, Color(0xFFCAC4D0), RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
      ) {
        Column(
          modifier = Modifier.padding(18.dp)
        ) {
          // File path / Auto-save header
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            val dateStr = remember(elapsedTimeMillis) {
              SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            }
            Text(
              text = "DOC_$dateStr.txt",
              fontFamily = FontFamily.Monospace,
              fontSize = 10.sp,
              color = Color(0xFF79747E)
            )

            Box(
              modifier = Modifier
                .background(Color(0xFF6750A4).copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                .border(0.5.dp, Color(0xFF6750A4), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
              Text(
                text = strings.autoSaving,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6750A4)
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Lecture title field
          Text(
            text = strings.lectureTitleLabel,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF6750A4)
          )
          OutlinedTextField(
            value = lectureTitle,
            onValueChange = { viewModel.onTitleChange(it) },
            placeholder = { Text(strings.lectureTitlePlaceholder, fontSize = 12.sp) },
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp)
              .testTag("lecture_title_input"),
            singleLine = true,
            textStyle = TextStyle(fontSize = 13.sp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = Color(0xFF6750A4),
              unfocusedBorderColor = Color(0xFFCAC4D0)
            )
          )

          Spacer(modifier = Modifier.height(14.dp))

          // Raw Notes Text Box
          Text(
            text = if (language == AppLanguage.EN) "Active Lecture Notes:" else "දේශන සටහන් පෙළ:",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF6750A4)
          )
          
          OutlinedTextField(
            value = noteText,
            onValueChange = { viewModel.onNoteTextChange(it) },
            placeholder = {
              Text(
                text = strings.textPlaceholder,
                fontSize = 12.sp,
                lineHeight = 18.sp
              )
            },
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 150.dp, max = 280.dp)
              .padding(top = 4.dp)
              .testTag("notes_text_editor"),
            textStyle = TextStyle(
              fontSize = 14.sp,
              lineHeight = 21.sp,
              color = Color(0xFF1C1B1F)
            ),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = Color(0xFFFAFAFC),
              unfocusedContainerColor = Color(0xFFFAFAFC),
              focusedBorderColor = Color(0xFF6750A4),
              unfocusedBorderColor = Color(0xFFCAC4D0)
            ),
            shape = RoundedCornerShape(12.dp)
          )

          // Counter
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
          ) {
            Text(
              text = "${noteText.length} chars | ${noteText.split("\\s+".toRegex()).filter { it.isNotBlank() }.size} words",
              fontSize = 10.sp,
              color = Color.Gray
            )
          }
        }
      }

      // --- TIMER AND WAVEFORM GRAPH PANEL ---
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // Formatted Stopwatch Timer (minutes:seconds.centiseconds)
        val minutes = (elapsedTimeMillis / 1000) / 60
        val seconds = (elapsedTimeMillis / 1000) % 60
        val centis = (elapsedTimeMillis % 1000) / 10
        val formattedTimeStr = String.format(Locale.US, "%02d:%02d", minutes, seconds)
        val centisStr = String.format(Locale.US, ".%02d", centis)

        Row(
          verticalAlignment = Alignment.Bottom,
          modifier = Modifier.testTag("recording_timer")
        ) {
          Text(
            text = formattedTimeStr,
            fontSize = 38.sp,
            fontWeight = FontWeight.Light,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF1C1B1F)
          )
          Text(
            text = centisStr,
            fontSize = 20.sp,
            fontWeight = FontWeight.Light,
            fontFamily = FontFamily.Monospace,
            color = Color(0xFF1C1B1F).copy(alpha = 0.5f),
            modifier = Modifier.padding(bottom = 4.dp)
          )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Waveform Bars (16 columns showing sound/speech amplitude)
        Row(
          modifier = Modifier
            .height(28.dp)
            .fillMaxWidth(0.5f),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically
        ) {
          if (recordState == RecordState.RECORDING && waveformPoints.isNotEmpty()) {
            waveformPoints.forEach { amp ->
              val barHeight = (amp * 28f).coerceIn(4f, 28f).dp
              Box(
                modifier = Modifier
                  .width(4.dp)
                  .height(barHeight)
                  .clip(RoundedCornerShape(2.dp))
                  .background(Color(0xFF6750A4))
              )
            }
          } else {
            // Static silent layout
            repeat(15) { index ->
              val staticHeight = if (index % 3 == 0) 6.dp else if (index % 2 == 0) 12.dp else 4.dp
              Box(
                modifier = Modifier
                  .width(4.dp)
                  .height(staticHeight)
                  .clip(RoundedCornerShape(2.dp))
                  .background(Color.LightGray)
              )
            }
          }
        }
      }

      // --- MAIN CONTROL CONSOLE BUTTONS ---
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Restart / Fresh start button
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          IconButton(
            onClick = { viewModel.restartRecording() },
            modifier = Modifier
              .size(48.dp)
              .border(1.dp, Color(0xFFCAC4D0), CircleShape)
              .testTag("restart_button"),
            colors = IconButtonDefaults.iconButtonColors(contentColor = Color(0xFF49454F))
          ) {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = "Restart note"
            )
          }
          Text(
            text = if (language == AppLanguage.EN) "Restart" else "මුල සිට",
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF49454F),
            modifier = Modifier.padding(top = 4.dp)
          )
        }

        // Primary Start/Pause controls
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          IconButton(
            onClick = {
              when (recordState) {
                RecordState.IDLE -> {
                  val permissionCheck = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                  )
                  if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
                    viewModel.startRecording()
                  } else {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                  }
                }
                RecordState.RECORDING -> viewModel.pauseRecording()
                RecordState.PAUSED -> viewModel.resumeRecording()
              }
            },
            modifier = Modifier
              .size(72.dp)
              .clip(RoundedCornerShape(24.dp))
              .background(Color(0xFFEADDFF))
              .testTag("main_record_action"),
            colors = IconButtonDefaults.iconButtonColors(contentColor = Color(0xFF21005D))
          ) {
            AnimatedContent(
              targetState = recordState,
              label = "recordIcon"
            ) { state ->
              when (state) {
                RecordState.IDLE -> {
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .clip(CircleShape)
                      .background(Color(0xFF21005D))
                  )
                }
                RecordState.RECORDING -> {
                  // Double vertical lines for pause
                  Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(width = 6.dp, height = 20.dp).background(Color(0xFF21005D)))
                    Box(modifier = Modifier.size(width = 6.dp, height = 20.dp).background(Color(0xFF21005D)))
                  }
                }
                RecordState.PAUSED -> {
                  Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Resume",
                    modifier = Modifier.size(36.dp)
                  )
                }
              }
            }
          }
          
          Text(
            text = when (recordState) {
              RecordState.IDLE -> strings.startBtn
              RecordState.RECORDING -> strings.pauseBtn
              RecordState.PAUSED -> strings.resumeBtn
            },
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF21005D),
            modifier = Modifier.padding(top = 6.dp)
          )
        }

        // Done & Save notes button
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          IconButton(
            onClick = { viewModel.stopAndSaveRecording() },
            enabled = recordState != RecordState.IDLE,
            modifier = Modifier
              .size(48.dp)
              .border(
                width = 1.dp,
                color = if (recordState != RecordState.IDLE) Color(0xFF6750A4) else Color.LightGray,
                shape = CircleShape
              )
              .testTag("save_note_button"),
            colors = IconButtonDefaults.iconButtonColors(
              contentColor = Color(0xFF6750A4),
              disabledContentColor = Color.LightGray
            )
          ) {
            Icon(
              imageVector = Icons.Default.Check,
              contentDescription = "Save and close lecture note"
            )
          }
          Text(
            text = strings.saveBtn,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = if (recordState != RecordState.IDLE) Color(0xFF6750A4) else Color.LightGray,
            modifier = Modifier.padding(top = 4.dp)
          )
        }
      }

      // --- GEMINI AI POWERED HELPERS ---
      Text(
        text = if (language == AppLanguage.EN) "Gemini AI Lecture Assistant" else "Gemini AI සහායක මෙවලම්",
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF6750A4),
        modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp)
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        Button(
          onClick = { viewModel.runAiSummary(noteText) },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEADDFF), contentColor = Color(0xFF21005D)),
          shape = RoundedCornerShape(12.dp)
        ) {
          Text(strings.aiSummaryBtn, fontSize = 12.sp)
        }

        Button(
          onClick = { viewModel.runAiStructure(noteText) },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEADDFF), contentColor = Color(0xFF21005D)),
          shape = RoundedCornerShape(12.dp)
        ) {
          Text(strings.aiBlueprintBtn, fontSize = 12.sp)
        }

        Button(
          onClick = { viewModel.runAiTranslation(noteText) },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEADDFF), contentColor = Color(0xFF21005D)),
          shape = RoundedCornerShape(12.dp)
        ) {
          Text(strings.aiTranslateBtn, fontSize = 12.sp)
        }
      }

      // AI Result Box
      if (isAiLoading || aiResult != null) {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .border(1.dp, Color(0xFF6750A4), RoundedCornerShape(16.dp)),
          colors = CardDefaults.cardColors(containerColor = Color(0xFFFBF9FF))
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                strings.aiResultTitle,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6750A4)
              )
              IconButton(onClick = { viewModel.clearAiResult() }, modifier = Modifier.size(24.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isAiLoading) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(vertical = 16.dp)
              ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color(0xFF6750A4), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Text(strings.aiProcessing, fontSize = 12.sp, color = Color(0xFF6750A4))
              }
            } else {
              Text(
                text = aiResult ?: "",
                fontSize = 13.sp,
                color = Color(0xFF1C1B1F),
                lineHeight = 18.sp,
                modifier = Modifier.padding(bottom = 12.dp)
              )

              // Insert result to active note button
              Button(
                onClick = {
                  aiResult?.let {
                    val connector = if (noteText.isEmpty()) "" else "\n\n=== AI ADDENDUM ===\n"
                    viewModel.onNoteTextChange(noteText + connector + it)
                    viewModel.clearAiResult()
                  }
                },
                modifier = Modifier.align(Alignment.End),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                shape = RoundedCornerShape(10.dp)
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.appendBtnText, fontSize = 11.sp)
              }
            }
          }
        }
      }

      // App system status bubble toast
      if (statusMessage.isNotBlank()) {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
          colors = CardDefaults.cardColors(containerColor = Color(0xFFEADDFF))
        ) {
          Text(
            text = statusMessage,
            fontSize = 12.sp,
            color = Color(0xFF21005D),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      // --- PREVIOUS SESSIONS TEXT FOLDER LIST ---
      Spacer(modifier = Modifier.height(18.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = strings.localFolderHeader,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFF1C1B1F)
        )
        
        Box(
          modifier = Modifier
            .background(Color.LightGray.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
          Text(text = "LiveNotes/", fontSize = 10.sp, color = Color.Gray, fontFamily = FontFamily.Monospace)
        }
      }

      if (savedSessions.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .border(1.dp, Color.LightGray.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(20.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = strings.emptyNotes,
            fontSize = 12.sp,
            color = Color.Gray,
            textAlign = TextAlign.Center,
            lineHeight = 18.sp
          )
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          savedSessions.forEach { session ->
            Card(
              modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, Color(0xFFCAC4D0), RoundedCornerShape(16.dp)),
              colors = CardDefaults.cardColors(containerColor = Color.White),
              shape = RoundedCornerShape(16.dp)
            ) {
              Column(
                modifier = Modifier.padding(14.dp)
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.Top
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = session.title,
                      fontSize = 14.sp,
                      fontWeight = FontWeight.Bold,
                      color = Color(0xFF6750A4)
                    )
                    
                    Text(
                      text = "${strings.filenameTitle} ${session.fileName}",
                      fontSize = 10.sp,
                      fontFamily = FontFamily.Monospace,
                      color = Color.Gray,
                      modifier = Modifier.padding(top = 2.dp)
                    )
                  }

                  // Delete Note Session button
                  IconButton(
                    onClick = { viewModel.deleteNote(session) },
                    modifier = Modifier
                      .size(28.dp)
                      .testTag("delete_${session.id}")
                  ) {
                    Icon(
                      imageVector = Icons.Default.Delete,
                      contentDescription = strings.deleteLbl,
                      tint = Color(0xFFB3261E),
                      modifier = Modifier.size(18.dp)
                    )
                  }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Saved content text block (collapsible preview)
                Text(
                  text = session.content,
                  fontSize = 12.sp,
                  color = Color(0xFF1C1B1F),
                  maxLines = 3,
                  modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF9F9FB), RoundedCornerShape(8.dp))
                    .padding(8.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  // Metadata: Timestamp + Duration
                  val displayDate = remember(session.dateCreated) {
                    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(session.dateCreated))
                  }
                  Column {
                    Text(
                      text = displayDate,
                      fontSize = 10.sp,
                      color = Color.Gray
                    )
                    Text(
                      text = "${strings.durationLbl}: ${session.durationSeconds} ${strings.secText}",
                      fontSize = 10.sp,
                      color = Color.Gray
                    )
                  }

                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Share raw text notes action
                    Button(
                      onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                          type = "text/plain"
                          putExtra(Intent.EXTRA_SUBJECT, session.title)
                          putExtra(Intent.EXTRA_TEXT, session.content)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, strings.shareLbl))
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = Color.LightGray.copy(alpha = 0.3f), contentColor = Color(0xFF49454F)),
                      shape = RoundedCornerShape(8.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                      modifier = Modifier.height(32.dp)
                    ) {
                      Text(strings.shareLbl, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    // Playback audio card button
                    if (session.audioPath != null) {
                      val isPlayingThis = currentlyPlayingId == session.id
                      Button(
                        onClick = {
                          if (isPlayingThis) {
                            viewModel.stopAudio()
                          } else {
                            viewModel.playAudio(session)
                          }
                        },
                        colors = ButtonDefaults.buttonColors(
                          containerColor = if (isPlayingThis) Color(0xFFB3261E) else Color(0xFF6750A4),
                          contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier
                          .height(32.dp)
                          .testTag("play_audio_${session.id}")
                      ) {
                        Text(
                          text = if (isPlayingThis) strings.stopRecLbl else strings.playRecLbl,
                          fontSize = 10.sp,
                          fontWeight = FontWeight.Bold
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(40.dp))
    }
  }
}
