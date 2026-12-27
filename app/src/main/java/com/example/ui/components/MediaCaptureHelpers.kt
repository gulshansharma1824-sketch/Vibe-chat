package com.example.ui.components

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import java.io.File

class VoiceRecorderHelper(private val context: Context) {
  private var recorder: MediaRecorder? = null
  private var outputFile: File? = null

  fun start(): String? {
    stop()
    return runCatching {
      val file = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
      val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        MediaRecorder(context)
      } else {
        @Suppress("DEPRECATION")
        MediaRecorder()
      }
      mr.setAudioSource(MediaRecorder.AudioSource.MIC)
      mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
      mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
      mr.setAudioSamplingRate(44100)
      mr.setAudioEncodingBitRate(96000)
      mr.setMaxDuration(10_000)
      mr.setOutputFile(file.absolutePath)
      mr.prepare()
      mr.start()
      recorder = mr
      outputFile = file
      file.absolutePath
    }.getOrNull()
  }

  fun amplitudeNormalized(): Float {
    val maxAmp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
    return (maxAmp / 22_000f).coerceIn(0.12f, 1f)
  }

  fun stop(): String? {
    val path = outputFile?.absolutePath
    runCatching {
      recorder?.stop()
    }
    runCatching {
      recorder?.release()
    }
    recorder = null
    return path?.takeIf { File(it).exists() && File(it).length() > 0L }
  }
}

class VoicePlayerHelper {
  private var player: MediaPlayer? = null

  fun play(path: String?, onComplete: () -> Unit): Boolean {
    stop()
    if (path.isNullOrBlank() || !File(path).exists()) return false
    return runCatching {
      val mp = MediaPlayer().apply {
        setDataSource(path)
        setOnCompletionListener {
          stop()
          onComplete()
        }
        prepare()
        start()
      }
      player = mp
      true
    }.getOrDefault(false)
  }

  fun stop() {
    runCatching { player?.stop() }
    runCatching { player?.release() }
    player = null
  }
}
