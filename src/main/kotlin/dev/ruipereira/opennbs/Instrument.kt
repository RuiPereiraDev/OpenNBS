package dev.ruipereira.opennbs

/**
 * Represents a custom instrument in a Note Block Song.
 *
 * @property name The display name of the instrument.
 * @property file The sound file path relative to the sounds directory.
 * @property key The base pitch key of the instrument, in `0..87` (standard 88-key piano range, `0` = A0, `87` = C8).
 * @property pressPianoKey Whether the piano key is visually pressed in the editor when playing the instrument.
 * @throws IllegalArgumentException if [key] is outside `0..87`.
 */
public data class Instrument(
    val name: String,
    val file: String,
    val key: Int = 45,
    val pressPianoKey: Boolean = false,
) {
    init {
        require(key in 0..87) { "Key must be between 0 and 87 (standard piano range)" }
    }

    /**
     * Returns whether this instrument is a tempo changer.
     *
     * An instrument is recognized as a tempo changer when its [name] equals [TEMPO_CHANGER_INSTRUMENT_NAME].
     *
     * @return `true` if this instrument is a tempo changer, `false` otherwise.
     * @see TempoChangeAPI
     */
    @TempoChangeAPI
    public fun isTempoChanger(): Boolean {
        return name == TEMPO_CHANGER_INSTRUMENT_NAME
    }

    /** Companion constants for [Instrument]. */
    public companion object {
        /**
         * The custom instrument [name] used to identify tempo changer instruments (`"Tempo Changer"`).
         *
         * @see TempoChangeAPI
         */
        @TempoChangeAPI
        public const val TEMPO_CHANGER_INSTRUMENT_NAME: String = "Tempo Changer"
    }
}
