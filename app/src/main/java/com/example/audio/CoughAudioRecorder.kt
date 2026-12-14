package com.example.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import com.example.data.model.AudioAnalysisMetrics
import com.example.data.model.AudioQualityStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.log10
import kotlin.math.sqrt

private const val TAG = "CoughAudioRecorder"
private const val SAMPLE_RATE = 16000
private const val MAX_DURATION_MS = 10_000L

class CoughAudioRecorder(private val context: Context) {

    private var recordingJob: Job? = null
    @Volatile
    private var isRecordingFlag = false

    @SuppressLint("MissingPermission")
    fun startRecording(
        scope: CoroutineScope,
        onProgress: (elapsedMs: Long, amplitude: Float) -> Unit,
        onCompleted: (AudioAnalysisMetrics) -> Unit,
        onError: (String) -> Unit
    ) {
        if (isRecordingFlag) return
        isRecordingFlag = true

        recordingJob = scope.launch(Dispatchers.IO) {
            val minBufSize = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = maxOf(minBufSize, SAMPLE_RATE / 5 * 2)

            var audioRecord: AudioRecord? = null
            try {
                audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize
                )

                if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                    throw IllegalStateException("AudioRecord failed to initialize.")
                }

                val pcmStream = ByteArrayOutputStream()
                val shortBuffer = ShortArray(bufferSize / 2)
                val frameRmsList = mutableListOf<Double>()
                var maxPeak = 0

                audioRecord.startRecording()
                val startTimeMs = System.currentTimeMillis()

                while (isActive && isRecordingFlag) {
                    val elapsedMs = System.currentTimeMillis() - startTimeMs
                    if (elapsedMs >= MAX_DURATION_MS) {
                        isRecordingFlag = false
                        break
                    }

                    val readCount = audioRecord.read(shortBuffer, 0, shortBuffer.size)
                    if (readCount > 0) {
                        val byteBuf = ByteBuffer.allocate(readCount * 2).order(ByteOrder.LITTLE_ENDIAN)
                        var sumSquares = 0.0
                        for (i in 0 until readCount) {
                            val sample = shortBuffer[i]
                            byteBuf.putShort(sample)
                            val absVal = kotlin.math.abs(sample.toInt())
                            if (absVal > maxPeak) maxPeak = absVal
                            val normalized = sample / 32768.0
                            sumSquares += normalized * normalized
                        }
                        pcmStream.write(byteBuf.array())

                        val frameRms = sqrt(sumSquares / readCount)
                        frameRmsList.add(frameRms)

                        val normalizedAmp = (frameRms * 4.5).toFloat().coerceIn(0.05f, 1.0f)
                        withContext(Dispatchers.Main) {
                            onProgress(elapsedMs.coerceAtMost(MAX_DURATION_MS), normalizedAmp)
                        }
                    }
                }

                runCatching { audioRecord.stop() }
                val totalDurationMs = (System.currentTimeMillis() - startTimeMs).coerceAtMost(MAX_DURATION_MS)
                val pcmBytes = pcmStream.toByteArray()

                val dir = File(context.filesDir, "cough_recordings").apply { mkdirs() }
                val outFile = File(dir, "cough_${System.currentTimeMillis()}.wav")
                writeWavFile(outFile, pcmBytes, SAMPLE_RATE, 1, 16)

                val metrics = evaluateQuality(
                    filePath = outFile.absolutePath,
                    durationSeconds = totalDurationMs / 1000f,
                    frameRmsList = frameRmsList,
                    maxPeak = maxPeak
                )

                withContext(Dispatchers.Main) {
                    onCompleted(metrics)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                Log.e(TAG, "Missing microphone permission", e)
                withContext(Dispatchers.Main) {
                    onError(e.localizedMessage ?: "Microphone permission denied.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to record cough audio", e)
                withContext(Dispatchers.Main) {
                    onError(e.localizedMessage ?: "Failed to record audio.")
                }
            } finally {
                isRecordingFlag = false
                runCatching { audioRecord?.release() }
            }
        }
    }

    fun stopRecording() {
        isRecordingFlag = false
    }

    private fun evaluateQuality(
        filePath: String,
        durationSeconds: Float,
        frameRmsList: List<Double>,
        maxPeak: Int
    ): AudioAnalysisMetrics {
        val avgRms = if (frameRmsList.isNotEmpty()) frameRmsList.average() else 0.0001
        val rmsDb = 20.0 * log10(avgRms.coerceAtLeast(1e-5))
        val peakRatio = (maxPeak / 32768f).coerceIn(0f, 1f)

        val sortedFrames = frameRmsList.sorted()
        val p20 = if (sortedFrames.isNotEmpty()) sortedFrames[(sortedFrames.size * 0.20).toInt().coerceAtMost(sortedFrames.lastIndex)] else 0.0
        val p90 = if (sortedFrames.isNotEmpty()) sortedFrames[(sortedFrames.size * 0.90).toInt().coerceAtMost(sortedFrames.lastIndex)] else 0.001
        val noiseFloorRatio = if (p90 > 0.001) (p20 / p90).toFloat().coerceIn(0f, 1f) else 0f

        val qualityStatus = when {
            durationSeconds < 5.0f -> AudioQualityStatus.TOO_SHORT
            rmsDb < -44.0 || peakRatio < 0.06f -> AudioQualityStatus.TOO_WEAK
            noiseFloorRatio > 0.65f && p20 > 0.03 -> AudioQualityStatus.HIGH_NOISE
            else -> AudioQualityStatus.GOOD
        }

        return AudioAnalysisMetrics(
            filePath = filePath,
            durationSeconds = durationSeconds,
            rmsDb = rmsDb,
            peakRatio = peakRatio,
            noiseFloorRatio = noiseFloorRatio,
            qualityStatus = qualityStatus
        )
    }

    private fun writeWavFile(
        outFile: File,
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ) {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val totalDataLen = dataSize + 36

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray())
        header.putInt(totalDataLen)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16) // Subchunk1Size for PCM
        header.putShort(1.toShort()) // AudioFormat PCM = 1
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(byteRate)
        header.putShort((channels * bitsPerSample / 8).toShort())
        header.putShort(bitsPerSample.toShort())
        header.put("data".toByteArray())
        header.putInt(dataSize)

        FileOutputStream(outFile).use { fos ->
            fos.write(header.array())
            fos.write(pcmData)
        }
    }
}
