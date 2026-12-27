package com.scaleshifter.kotlin

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Plays individual note assets and schedules sequential playback for a fretboard strum. */
class NotePlayer(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private val players = mutableSetOf<MediaPlayer>()

    /** Plays the MIDI asset corresponding to [position], releasing the player when playback ends. */
    fun play(position: Position) {
        val player = MediaPlayer()
        try {
            context.assets.openFd("${position.octave}_${position.note.assetName()}.mid").use {
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            players.add(player)
            player.setOnCompletionListener { release(it) }
            player.setOnErrorListener { mp, _, _ -> release(mp); true }
            player.prepare()
            player.start()
        } catch (_: Exception) {
            release(player)
        }
    }

    /** Cancels any pending strum and plays the board's strings in sequence. */
    fun strum(board: FretBoard) {
        handler.removeCallbacksAndMessages(null)
        val notes = GuitarString.entries.reversed().map { board.position(it, board.capo) }
        notes.forEachIndexed { index, note -> handler.postDelayed({ play(note) }, index * 300L) }
    }

    /** Removes [player] from the active set and releases its resources. */
    private fun release(player: MediaPlayer) {
        players.remove(player)
        player.release()
    }

    /** Cancels scheduled notes and releases every active player. */
    fun stop() {
        handler.removeCallbacksAndMessages(null)
        players.toList().forEach(::release)
    }
}

/** Estimates pitch from PCM samples using a difference function. */
object PitchDetector {
    /** Returns the estimated frequency in hertz, or zero for silence or unpitched input. */
    fun frequency(samples: ShortArray, sampleRate: Int): Double {
        if (samples.isEmpty()) return 0.0
        val rms = sqrt(samples.sumOf { it.toDouble() * it } / samples.size)
        if (rms < 60 || rms > 5600) return 0.0
        val minLag = (sampleRate / 1760).coerceAtLeast(2)
        val maxLag = (sampleRate / 40).coerceAtMost(samples.size / 2 - 1)
        if (maxLag <= minLag) return 0.0
        val difference = DoubleArray(maxLag + 1)
        for (lag in 1..maxLag) {
            var sum = 0.0
            for (i in 0 until samples.size / 2) {
                val delta = samples[i].toDouble() - samples[i + lag]
                sum += delta * delta
            }
            difference[lag] = sum
        }
        var running = 0.0
        for (lag in 1..maxLag) {
            running += difference[lag]
            difference[lag] = if (running == 0.0) 1.0 else difference[lag] * lag / running
        }
        var lag = minLag
        while (lag < maxLag) {
            if (difference[lag] < 0.15) {
                while (lag + 1 <= maxLag && difference[lag + 1] < difference[lag]) lag++
                val left = difference[lag - 1]
                val mid = difference[lag]
                val right = difference[(lag + 1).coerceAtMost(maxLag)]
                val denominator = 2 * (2 * mid - left - right)
                val refined = if (denominator == 0.0) lag.toDouble() else lag + (right - left) / denominator
                return sampleRate / refined
            }
            lag++
        }
        return 0.0
    }

    /** Formats a frequency as a note name, octave, frequency, and cent deviation. */
    fun describe(frequency: Double): String {
        if (frequency <= 0) return "Kein Ton erkannt"
        val midi = (69 + 12 * ln(frequency / 440.0) / ln(2.0)).roundToInt()
        val reference = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
        val cents = (1200 * ln(frequency / reference) / ln(2.0)).roundToInt()
        return "${Note.entries[pitchClass(midi)].display()}${midi / 12 - 1}  ·  %.1f Hz  ·  %+d Cent".format(frequency, cents)
    }
}

/** Captures microphone audio on a worker thread and reports detected pitches through [onResult]. */
class GuitarTuner(private val onResult: (String) -> Unit) {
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
                val minBytes = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                require(minBytes > 0) { "Audioaufnahme nicht verfügbar" }
                recorder = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBytes, 8192))
                check(recorder.state == AudioRecord.STATE_INITIALIZED) { "Audioaufnahme nicht verfügbar" }
                recorder.startRecording()
                val samples = ShortArray(4096)
                while (running.get()) {
                    var count = 0
                    while (running.get() && count < samples.size) {
                        val read = recorder.read(samples, count, samples.size - count)
                        if (read <= 0) error("Audioaufnahme unterbrochen ($read)")
                        count += read
                    }
                    if (running.get()) {
                        val text = PitchDetector.describe(PitchDetector.frequency(samples, rate))
                        handler.post { if (running.get()) onResult(text) }
                    }
                }
            } catch (e: Exception) {
                if (running.get()) handler.post { if (session === running) onResult(e.message ?: "Audiofehler") }
            } finally {
                try { recorder?.stop() } catch (_: IllegalStateException) { }
                recorder?.release()
                running.set(false)
            }
        }.also { it.start() }
    }

    /** Stops audio capture, waits briefly for the worker, and removes pending callbacks. */
    fun stop() {
        session?.set(false)
        thread?.join(500)
        if (thread?.isAlive != true) thread = null
        session = null
        handler.removeCallbacksAndMessages(null)
    }
}



