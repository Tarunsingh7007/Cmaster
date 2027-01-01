package com.cmaster.livesubtitles.engine

import java.io.ByteArrayOutputStream
import kotlin.math.sqrt

/**
 * Simple energy-based Voice Activity Detector (VAD) + PCM16-to-WAV encoder
 * for Phone Audio (AudioPlaybackCapture) real-time chunk streaming.
 */
class AudioChunkEncoder(
    private val sampleRate: Int = 16000,
    private val silenceThresholdRms: Double = 320.0,
    private val maxChunkMs: Long = 3500L,
    private val minSpeechMs: Long = 450L,
    private val silenceEndMs: Long = 550L
) {
    private val pcmBuffer = ByteArrayOutputStream()
    private var speechStarted = false
    private var speechDurationMs = 0L
    private var trailingSilenceMs = 0L
    private var totalChunkMs = 0L

    @Volatile
    var lastRms: Double = 0.0
        private set

    /**
     * Feeds 16-bit mono PCM bytes. Returns a complete WAV byte array when an utterance
     * finishes or hits the streaming chunk cap; otherwise null.
     */
    fun feed(pcm: ByteArray, length: Int): ByteArray? {
        if (length <= 0) return null
        val frameMs = (length / 2.0 / sampleRate * 1000.0).toLong().coerceAtLeast(1L)
        val rms = calculateRms(pcm, length)
        lastRms = rms

        if (rms >= silenceThresholdRms) {
            speechStarted = true
            speechDurationMs += frameMs
            trailingSilenceMs = 0L
        } else if (speechStarted) {
            trailingSilenceMs += frameMs
        }

        if (speechStarted) {
            pcmBuffer.write(pcm, 0, length)
            totalChunkMs += frameMs

            val shouldFlushOnSilence = trailingSilenceMs >= silenceEndMs && speechDurationMs >= minSpeechMs
            val shouldFlushOnMaxLen = totalChunkMs >= maxChunkMs

            if (shouldFlushOnSilence || shouldFlushOnMaxLen) {
                return flush()
            }
        }
        return null
    }

    fun flush(): ByteArray? {
        if (pcmBuffer.size() == 0 || speechDurationMs < minSpeechMs) {
            reset()
            return null
        }
        val raw = pcmBuffer.toByteArray()
        reset()
        return wrapPcmInWav(raw, sampleRate, channels = 1, bitsPerSample = 16)
    }

    fun reset() {
        pcmBuffer.reset()
        speechStarted = false
        speechDurationMs = 0L
        trailingSilenceMs = 0L
        totalChunkMs = 0L
    }

    private fun calculateRms(pcm: ByteArray, length: Int): Double {
        var sum = 0.0
        var count = 0
        var i = 0
        while (i + 1 < length) {
            val sample = ((pcm[i + 1].toInt() shl 8) or (pcm[i].toInt() and 0xFF)).toShort().toDouble()
            sum += sample * sample
            count++
            i += 2
        }
        return if (count == 0) 0.0 else sqrt(sum / count)
    }

    companion object {
        fun wrapPcmInWav(
            pcmData: ByteArray,
            sampleRate: Int,
            channels: Int,
            bitsPerSample: Int
        ): ByteArray {
            val byteRate = sampleRate * channels * bitsPerSample / 8
            val blockAlign = channels * bitsPerSample / 8
            val totalDataLen = pcmData.size + 36
            val header = ByteArray(44)

            // RIFF header
            header[0] = 'R'.code.toByte()
            header[1] = 'I'.code.toByte()
            header[2] = 'F'.code.toByte()
            header[3] = 'F'.code.toByte()
            writeIntLE(header, 4, totalDataLen)
            header[8] = 'W'.code.toByte()
            header[9] = 'A'.code.toByte()
            header[10] = 'V'.code.toByte()
            header[11] = 'E'.code.toByte()

            // fmt subchunk
            header[12] = 'f'.code.toByte()
            header[13] = 'm'.code.toByte()
            header[14] = 't'.code.toByte()
            header[15] = ' '.code.toByte()
            writeIntLE(header, 16, 16)
            writeShortLE(header, 20, 1) // PCM
            writeShortLE(header, 22, channels)
            writeIntLE(header, 24, sampleRate)
            writeIntLE(header, 28, byteRate)
            writeShortLE(header, 32, blockAlign)
            writeShortLE(header, 34, bitsPerSample)

            // data subchunk
            header[36] = 'd'.code.toByte()
            header[37] = 'a'.code.toByte()
            header[38] = 't'.code.toByte()
            header[39] = 'a'.code.toByte()
            writeIntLE(header, 40, pcmData.size)

            val out = ByteArray(header.size + pcmData.size)
            System.arraycopy(header, 0, out, 0, header.size)
            System.arraycopy(pcmData, 0, out, header.size, pcmData.size)
            return out
        }

        private fun writeIntLE(buf: ByteArray, offset: Int, value: Int) {
            buf[offset] = (value and 0xFF).toByte()
            buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
            buf[offset + 2] = ((value shr 16) and 0xFF).toByte()
            buf[offset + 3] = ((value shr 24) and 0xFF).toByte()
        }

        private fun writeShortLE(buf: ByteArray, offset: Int, value: Int) {
            buf[offset] = (value and 0xFF).toByte()
            buf[offset + 1] = ((value shr 8) and 0xFF).toByte()
        }
    }
}
