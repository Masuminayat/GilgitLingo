package com.gilgitlingo.app.utils

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import java.io.File

class AudioPlayer(private val context: Context) {

    private var player: ExoPlayer? = null
    var onPlaybackStateChanged: ((Boolean) -> Unit)? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            onPlaybackStateChanged?.invoke(isPlaying)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                onPlaybackStateChanged?.invoke(false)
            }
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        if (player == null) {
            player = ExoPlayer.Builder(context).build().apply {
                addListener(playerListener)
            }
        }
        return player!!
    }

    fun playWordAudio(audioFileName: String) {
        val fileName = if (audioFileName.endsWith(".wav")) audioFileName else "$audioFileName.wav"
        playAssetAudio("audio/burushaski_word/$fileName")
    }

    fun playPhraseAudio(audioFileName: String) {
        val fileName = if (audioFileName.endsWith(".wav")) audioFileName else "$audioFileName.wav"
        playAssetAudio("audio/burushaski_phrase/$fileName")
    }

    fun playFile(file: File) {
        try {
            val exo = ensurePlayer()
            exo.stop()
            val mediaItem = MediaItem.fromUri(Uri.fromFile(file))
            exo.setMediaItem(mediaItem)
            exo.prepare()
            exo.play()
        } catch (e: Exception) {
            Log.e("AudioPlayer", "Error playing file: ${file.absolutePath}", e)
        }
    }

    fun playUrl(url: String) {
        try {
            val exo = ensurePlayer()
            exo.stop()
            val mediaItem = MediaItem.fromUri(url)
            exo.setMediaItem(mediaItem)
            exo.prepare()
            exo.play()
        } catch (e: Exception) {
            Log.e("AudioPlayer", "Error playing URL: $url", e)
        }
    }

    @OptIn(UnstableApi::class)
    private fun playAssetAudio(assetPath: String) {
        try {
            val exo = ensurePlayer()
            exo.stop()
            // Media3 asset URI format: asset:///path/to/asset
            val assetUri = Uri.parse("asset:///$assetPath")
            val mediaItem = MediaItem.fromUri(assetUri)
            exo.setMediaItem(mediaItem)
            exo.prepare()
            exo.play()
        } catch (e: Exception) {
            Log.e("AudioPlayer", "Error playing audio: $assetPath", e)
        }
    }

    fun stop() {
        player?.stop()
    }

    fun release() {
        player?.removeListener(playerListener)
        player?.release()
        player = null
    }
}
