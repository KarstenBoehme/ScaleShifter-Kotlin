package com.scaleshifter.kotlin

import android.content.Context
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.models.GuitarString
import com.scaleshifter.kotlin.models.Position

/**
 * Plays individual note assets and schedules sequential playback for a
 * fretboard strum.
 */
class NotePlayer(private val context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private val players = mutableSetOf<MediaPlayer>()

    /**
     * Plays the MIDI asset corresponding to [position], releasing the player
     * when playback ends.
     */
    fun play(position: Position) {
        val player = MediaPlayer()
        try {
            val asset =
                "${position.octave}_${position.note.assetName()}.mid"
            context.assets.openFd(asset).use {
                player.setDataSource(
                    it.fileDescriptor,
                    it.startOffset,
                    it.length
                )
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
        val notes = GuitarString.entries.reversed().map {
            board.position(it, board.capo)
        }
        notes.forEachIndexed { index, note ->
            handler.postDelayed({ play(note) }, index * 300L)
        }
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
