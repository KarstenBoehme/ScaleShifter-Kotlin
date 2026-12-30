package com.scaleshifter.kotlin.pitchdetector

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Captures microphone audio on a worker thread and reports detected pitches
 * through [onResult].
 */
class GuitarTuner(
    private val onResult: (PitchReading?, String?) -> Unit
) {
    private var session: AtomicBoolean? = null
    private var thread: Thread? = null
    private val handler = Handler(Looper.getMainLooper())

    /** Starts audio capture unless a tuner session is already running. */
    @SuppressLint("MissingPermission")
    fun start() {
        if (session?.get() == true || thread?.isAlive == true) return
        val running = AtomicBoolean(true)
        session = running
        thread = Thread {
            var recorder: AudioRecord? = null
            try {
                val rate = 44100
                val minBytes = AudioRecord.getMinBufferSize(
                    rate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                require(minBytes > 0) { "Audio recording unavailable" }
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    rate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minBytes, 8192)
                )
                check(
                    recorder.state == AudioRecord.STATE_INITIALIZED
                ) { "Audio recording unavailable" }
                recorder.startRecording()
                val samples = ShortArray(4096)
                while (running.get()) {
                    var count = 0
                    while (running.get() && count < samples.size) {
                        val read = recorder.read(
                            samples,
                            count,
                            samples.size - count
                        )
                        if (read <= 0) {
                            error("Audio recording interrupted ($read)")
                        }
                        count += read
                    }
                    if (running.get()) {
                        val reading = PitchDetector.reading(
                            PitchDetector.frequency(samples, rate)
                        )
                        handler.post {
                            if (running.get()) onResult(reading, null)
                        }
                    }
                }
            } catch (e: Exception) {
                if (running.get()) {
                    handler.post {
                        if (session === running) {
                            onResult(null, e.message ?: "Audio error")
                        }
                    }
                }
            } finally {
                try { recorder?.stop() } catch (_: IllegalStateException) { }
                recorder?.release()
                running.set(false)
            }
        }.also { it.start() }
    }

    /**
     * Stops audio capture, waits briefly for the worker, and removes
     * pending callbacks.
     */
    fun stop() {
        session?.set(false)
        thread?.join(500)
        if (thread?.isAlive != true) thread = null
        session = null
        handler.removeCallbacksAndMessages(null)
    }
}
