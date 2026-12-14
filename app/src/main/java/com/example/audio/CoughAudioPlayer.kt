package com.example.audio

import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "CoughAudioPlayer"

class CoughAudioPlayer {

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    fun play(
        filePath: String,
        scope: CoroutineScope,
        onProgress: (Float) -> Unit,
        onCompleted: () -> Unit,
        onError: (String) -> Unit
    ) {
        stop()
        try {
            val player = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    stop()
                    onCompleted()
                }
                start()
            }
            mediaPlayer = player

            progressJob = scope.launch(Dispatchers.Main) {
                while (isActive && mediaPlayer?.isPlaying == true) {
                    val duration = mediaPlayer?.duration?.coerceAtLeast(1) ?: 1
                    val pos = mediaPlayer?.currentPosition ?: 0
                    onProgress((pos.toFloat() / duration.toFloat()).coerceIn(0f, 1f))
                    delay(80L)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play audio", e)
            stop()
            onError(e.localizedMessage ?: "Playback failed")
        }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        runCatching {
            mediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        }
        mediaPlayer = null
    }
}
