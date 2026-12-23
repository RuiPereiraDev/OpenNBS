package dev.ruipereira.opennbs

/**
 * Represents a layer in a Note Block Song.
 *
 * @property name The display name of the layer.
 * @property isLocked Whether the layer is locked against editing.
 * @property volume The volume of the layer, in `0..100` (percentage).
 * @property panning The stereo panning of the layer, in `0..200` (`0` = left, `100` = center, `200` = right).
 * @property notes The [Note] entries in this layer, mapped by non-negative zero-based tick index.
 * @throws IllegalArgumentException if [volume] is outside `0..100`, [panning] is outside `0..200`, or any tick key in
 * [notes] is negative.
 */
public data class Layer(
    val name: String,
    val isLocked: Boolean = false,
    val volume: Int = 100,
    val panning: Int = 100,
    val notes: Map<Int, Note> = emptyMap()
) {
    init {
        require(volume in 0..100) { "Volume must be between 0 and 100" }
        require(panning in 0..200) { "Panning must be between 0 and 200" }
        require(notes.keys.all { it >= 0 }) { "Note ticks must be non-negative" }
    }
}
