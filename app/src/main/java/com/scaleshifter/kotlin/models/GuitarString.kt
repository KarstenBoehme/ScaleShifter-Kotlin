package com.scaleshifter.kotlin.models

/**
 * Guitar strings ordered from high E to low E, with their standard tuning
 * pitches.
 */
enum class GuitarString(val standard: Note, val standardMidi: Int) {
    HIGH_E(Note.E, 64),
    B(Note.B, 59),
    G(Note.G, 55),
    D(Note.D, 50),
    A(Note.A, 45),
    LOW_E(Note.E, 40)
}
