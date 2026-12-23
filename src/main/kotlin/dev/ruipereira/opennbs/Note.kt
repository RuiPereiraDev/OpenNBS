package dev.ruipereira.opennbs

/**
 * Represents a note in a Note Block Song.
 *
 * @property instrument The instrument ID, in `0..255`. IDs below [Song.vanillaInstrumentCount] reference built-in
 * instruments; higher IDs index into [Song.customInstruments].
 * @property key The musical key of the note, in `0..87` (standard 88-key piano range, `0` = A0, `87` = C8; Minecraft
 * note blocks span `33..57`).
 * @property volume The volume of the note, in `0..100` (percentage).
 * @property panning The stereo panning of the note, in `0..200` (`0` = left, `100` = center, `200` = right).
 * @property pitch The fine pitch adjustment of the note in cents, in `-32768..32767` (`100` cents = 1 semitone).
 * @throws IllegalArgumentException if any property is outside its valid range.
 */
public data class Note(
    val instrument: Int,
    val key: Int = 45,
    val volume: Int = 100,
    val panning: Int = 100,
    val pitch: Int = 0
) {
    init {
        require(instrument in 0..255) { "Instrument must be between 0 and 255" }
        require(key in 0..87) { "Key must be between 0 and 87 (standard piano range)" }
        require(volume in 0..100) { "Volume must be between 0 and 100" }
        require(panning in 0..200) { "Panning must be between 0 and 200" }
        require(pitch in Short.MIN_VALUE..Short.MAX_VALUE) { "Pitch must be between -32768 and 32767 cents" }
    }

    /**
     * Calculates the song tempo encoded by this note's [pitch].
     *
     * Computed as `abs(pitch) * 100 / 15`, expressed in hundredths of a tick per second (`TPS * 100`).
     *
     * @return The calculated tempo in `TPS * 100`.
     * @see TempoChangeAPI
     */
    @TempoChangeAPI
    public fun tempoFromPitch(): Int {
        return kotlin.math.abs(pitch) * 100 / 15
    }
}
