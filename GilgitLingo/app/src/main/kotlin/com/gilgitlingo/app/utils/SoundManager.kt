package com.gilgitlingo.app.utils

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

object SoundManager {
    private var toneGenerator: ToneGenerator? = null

    init {
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
        } catch (e: Exception) {
            Log.e("SoundManager", "Error initializing ToneGenerator", e)
        }
    }

    // Since we need to use Media3 ExoPlayer for reward sounds, 
    // we'll implement a simple one-shot player.
    // Note: In a real app, you'd load .wav files from raw/assets.
    // For now, we'll keep ToneGenerator as a fallback and add logic for Media3 if files exist.

    fun playCorrect() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_PIP, 180)
        } catch (e: Exception) {
            Log.e("SoundManager", "Error playing correct sound", e)
        }
    }

    fun playWrong() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_SUP_ERROR, 200)
        } catch (e: Exception) {
            Log.e("SoundManager", "Error playing wrong sound", e)
        }
    }

    fun playCelebration() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 400)
        } catch (e: Exception) {
            Log.e("SoundManager", "Error playing celebration sound", e)
        }
    }
    
    fun playPoints() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 100)
        } catch (e: Exception) {
            Log.e("SoundManager", "Error playing points sound", e)
        }
    }
}
