package com.gilgitlingo.app.utils

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.CountDownTimer
import android.util.Log
import java.io.File

class AudioRecorder(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var currentOutputFile: File? = null
    private var timer: CountDownTimer? = null

    var onRecordingProgress: ((secondsElapsed: Int) -> Unit)? = null
    var onMaxDurationReached: (() -> Unit)? = null

    fun startRecording(): File? {
        stopRecording()
        try {
            val audioDir = File(context.cacheDir, "recordings").apply { mkdirs() }
            val file = File(audioDir, "contrib_${System.currentTimeMillis()}.m4a")
            currentOutputFile = file

            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96000)
                setAudioSamplingRate(44100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }

            // Cap recording at 15 seconds
            timer = object : CountDownTimer(15000, 1000) {
                var elapsed = 0
                override fun onTick(millisUntilFinished: Long) {
                    elapsed++
                    onRecordingProgress?.invoke(elapsed)
                }

                override fun onFinish() {
                    onRecordingProgress?.invoke(15)
                    stopRecording()
                    onMaxDurationReached?.invoke()
                }
            }.start()

            return file
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Failed to start recording", e)
            stopRecording()
            return null
        }
    }

    fun stopRecording(): File? {
        timer?.cancel()
        timer = null
        try {
            mediaRecorder?.apply {
                try {
                    stop()
                } catch (e: Exception) {
                    // Ignore if stop called prematurely
                }
                release()
            }
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Error releasing recorder", e)
        }
        mediaRecorder = null
        return currentOutputFile
    }

    fun deleteCurrentRecording() {
        currentOutputFile?.let {
            if (it.exists()) it.delete()
        }
        currentOutputFile = null
    }
}
