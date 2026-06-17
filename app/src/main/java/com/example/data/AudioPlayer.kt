package com.example.data

import android.media.MediaPlayer
import android.util.Log
import java.io.File

class AudioPlayer {
  private var mediaPlayer: MediaPlayer? = null
  private var isPlaying = false
  private var currentPlayingPath: String? = null

  interface PlayerListener {
    fun onCompletion()
    fun onError(msg: String)
  }

  fun play(filePath: String, listener: PlayerListener): Boolean {
    stop()
    try {
      val file = File(filePath)
      if (!file.exists()) {
        listener.onError("File does not exist")
        return false
      }

      mediaPlayer = MediaPlayer().apply {
        setDataSource(filePath)
        prepare()
        start()
        setOnCompletionListener {
          this@AudioPlayer.isPlaying = false
          listener.onCompletion()
          stop()
        }
        setOnErrorListener { _, what, extra ->
          Log.e("AudioPlayer", "Error during playback: $what, $extra")
          listener.onError("Playback error")
          stop()
          true
        }
      }
      isPlaying = true
      currentPlayingPath = filePath
      return true
    } catch (e: Exception) {
      Log.e("AudioPlayer", "Error preparing player", e)
      listener.onError("Failed to play: ${e.localizedMessage}")
      return false
    }
  }

  fun stop() {
    try {
      mediaPlayer?.apply {
        try {
          if (isPlaying) {
            stop()
          }
        } catch (_: Exception) {}
        release()
      }
    } catch (e: Exception) {
      Log.e("AudioPlayer", "Error freeing mediaPlayer", e)
    } finally {
      mediaPlayer = null
      isPlaying = false
      currentPlayingPath = null
    }
  }

  fun getPlayProgress(): Pair<Int, Int> {
    val mp = mediaPlayer ?: return 0 to 0
    return try {
      mp.currentPosition to mp.duration
    } catch (e: Exception) {
      0 to 0
    }
  }

  fun isCurrentlyPlaying(path: String): Boolean {
    return isPlaying && currentPlayingPath == path
  }
}
