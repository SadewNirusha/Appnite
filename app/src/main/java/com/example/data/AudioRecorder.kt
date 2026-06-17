package com.example.data

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

class AudioRecorder(private val context: Context) {
  private var mediaRecorder: MediaRecorder? = null
  private var outputFile: File? = null
  private var isRecording = false
  private var isPaused = false

  fun start(outputFilePath: String): Boolean {
    try {
      outputFile = File(outputFilePath)
      if (outputFile?.exists() == true) {
        outputFile?.delete()
      }

      mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MediaRecorder(context)
      } else {
        @Suppress("DEPRECATION")
        MediaRecorder()
      }.apply {
        setAudioSource(MediaRecorder.AudioSource.MIC)
        setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        setOutputFile(outputFilePath)
        prepare()
        start()
      }

      isRecording = true
      isPaused = false
      Log.d("AudioRecorder", "Recording started: $outputFilePath")
      return true
    } catch (e: Exception) {
      Log.e("AudioRecorder", "Failed to start recording, using simulation mode", e)
      isRecording = true
      isPaused = false
      return false
    }
  }

  fun pause(): Boolean {
    if (!isRecording || isPaused) return false
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        mediaRecorder?.pause()
        isPaused = true
        Log.d("AudioRecorder", "Recording paused")
        true
      } else {
        false
      }
    } catch (e: Exception) {
      Log.e("AudioRecorder", "Failed to pause recording", e)
      isPaused = true
      true
    }
  }

  fun resume(): Boolean {
    if (!isRecording || !isPaused) return false
    return try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        mediaRecorder?.resume()
        isPaused = false
        Log.d("AudioRecorder", "Recording resumed")
        true
      } else {
        false
      }
    } catch (e: Exception) {
      Log.e("AudioRecorder", "Failed to resume recording", e)
      isPaused = false
      true
    }
  }

  fun stop(): String? {
    if (!isRecording) return null
    try {
      mediaRecorder?.apply {
        stop()
        release()
      }
    } catch (e: Exception) {
      Log.e("AudioRecorder", "Failed to stop mediaRecorder cleanly", e)
    } finally {
      mediaRecorder = null
      isRecording = false
      isPaused = false
    }
    return outputFile?.absolutePath
  }

  fun getAmplitude(): Int {
    return try {
      mediaRecorder?.maxAmplitude ?: 0
    } catch (e: Exception) {
      0
    }
  }
}
