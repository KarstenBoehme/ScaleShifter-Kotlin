package com.scaleshifter.kotlin.models

/**
 * A named scale whose [steps] encode successive semitone distances from
 * its root.
 */
data class Scale(val id: Int, val name: String, val steps: String) {
    /** Builds the set of pitch classes in this scale rooted at [root]. */
    fun notes(root: Note): Set<Note> {
        var offset = 0
        return buildSet {
            steps.forEach { step ->
                require(step in '1'..'9') { "Invalid scale steps: $steps" }
                add(root.transpose(offset))
                offset += step.digitToInt()
            }
        }
    }
}
