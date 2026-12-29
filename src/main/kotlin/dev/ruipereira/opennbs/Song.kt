package dev.ruipereira.opennbs

import java.util.Collections
import java.util.NavigableMap
import java.util.SortedMap
import java.util.TreeMap

/**
 * Represents a Note Block Song.
 *
 * @property name The name of the song.
 * @property version The NBS format [Version] of the song.
 * @property author The author of the song.
 * @property originalAuthor The original author of the song.
 * @property description The description of the song.
 * @property length The length of the song in ticks, in `0..65535`.
 * @property tempo The base tempo of the song in hundredths of a tick per second (`TPS * 100`), in `0..65535` (for
 * example, `1000` represents 10.00 TPS).
 * @property vanillaInstrumentCount The number of built-in instruments before [customInstruments] begin, in `0..255`.
 * Defaults to `20` for [Version.V6] and `16` for earlier versions.
 * @property autoSaving Whether auto-saving is enabled in the editor.
 * @property autoSavingDuration The auto-saving interval in minutes, in `0..255`.
 * @property timeSignature The time signature numerator (beats per measure over 4, e.g., `4` for 4/4), in `0..255`.
 * @property minutesSpent The number of minutes spent editing the song.
 * @property leftClicks The number of left clicks recorded while editing the song.
 * @property rightClicks The number of right clicks recorded while editing the song.
 * @property noteBlocksAdded The number of note blocks added while editing the song.
 * @property noteBlocksRemoved The number of note blocks removed while editing the song.
 * @property sourceFile The name of the imported source file (for example, a `.mid` or `.schematic` file).
 * @property looping Whether playback should loop when reaching the end of the song.
 * @property maxLoopCount The maximum number of loop repetitions, in `0..255` (`0` means infinite looping).
 * @property loopStartTick The zero-based tick where each loop iteration restarts, in `0..65535`.
 * @property layers The [Layer] entries of the song, mapped by zero-based layer index in `0..65534`.
 * @property customInstruments The custom [Instrument] definitions of the song (at most `255` entries).
 * @throws IllegalArgumentException if any property is outside its valid range, any key in [layers] is outside
 * `0..65534`, or [customInstruments] has more than `255` entries.
 */
public data class Song(
    val name: String,
    val version: Version = Version.V6,
    val author: String = "",
    val originalAuthor: String = "",
    val description: String = "",
    val length: Int = 0,
    val tempo: Int = 1000,
    val vanillaInstrumentCount: Int = if (version >= Version.V6) 20 else 16,
    val autoSaving: Boolean = false,
    val autoSavingDuration: Int = 10,
    val timeSignature: Int = 4,
    val minutesSpent: Int = 0,
    val leftClicks: Int = 0,
    val rightClicks: Int = 0,
    val noteBlocksAdded: Int = 0,
    val noteBlocksRemoved: Int = 0,
    val sourceFile: String = "",
    val looping: Boolean = false,
    val maxLoopCount: Int = 0,
    val loopStartTick: Int = 0,
    val layers: Map<Int, Layer> = emptyMap(),
    val customInstruments: List<Instrument> = emptyList()
) {
    init {
        require(length in 0..65535) { "Length must be between 0 and 65535" }
        require(tempo in 0..65535) { "Tempo must be between 0 and 65535" }
        require(vanillaInstrumentCount in 0..255) { "Vanilla instrument count must be between 0 and 255" }
        require(autoSavingDuration in 0..255) { "Auto-saving duration must be between 0 and 255" }
        require(timeSignature in 0..255) { "Time signature must be between 0 and 255" }
        require(maxLoopCount in 0..255) { "Max loop count must be between 0 and 255" }
        require(loopStartTick in 0..65535) { "Loop start tick must be between 0 and 65535" }
        require(layers.keys.all { it in 0..65534 }) { "Layer IDs must be between 0 and 65534" }
        require(customInstruments.size <= 255) { "Custom instrument count cannot exceed 255" }
    }

    /**
     * The number of [layers] in this song.
     */
    val layerCount: Int get() = layers.size

    /**
     * The number of [customInstruments] in this song.
     */
    val customInstrumentCount: Int get() = customInstruments.size

    @TempoChangeAPI
    private val _tempoChanges: NavigableMap<Int, Int> by lazy {
        if (customInstruments.none { it.isTempoChanger() }) {
            return@lazy Collections.emptyNavigableMap()
        }

        val changes = TreeMap<Int, Int>()
        val orderedLayers = if (layers is SortedMap) layers.values else layers.toSortedMap().values
        for (layer in orderedLayers) {
            for ([tick, note] in layer.notes) {
                if (note.instrument >= vanillaInstrumentCount) {
                    val index = note.instrument - vanillaInstrumentCount
                    val inst = customInstruments.getOrNull(index) ?: continue
                    if (inst.isTempoChanger()) changes[tick] = note.tempoFromPitch()
                }
            }
        }
        Collections.unmodifiableNavigableMap(changes)
    }

    /**
     * An unmodifiable map of tick index to tempo (in `TPS * 100`), sorted in ascending tick order.
     *
     * Derived lazily from notes whose instrument is a [tempo changer][Instrument.isTempoChanger]. When multiple layers
     * define a tempo change on the same tick, the layer with the highest index takes precedence.
     *
     * @see TempoChangeAPI
     */
    @TempoChangeAPI
    val tempoChanges: Map<Int, Int> get() = _tempoChanges

    /**
     * Whether this song contains any [tempoChanges].
     *
     * @see TempoChangeAPI
     */
    @TempoChangeAPI
    val hasTempoChanger: Boolean get() = _tempoChanges.isNotEmpty()

    /**
     * Returns the effective tempo at [tick], in `TPS * 100`.
     *
     * Returns the value of the most recent entry in [tempoChanges] at or before [tick], or the base [tempo] if no tempo
     * change applies yet.
     *
     * @param tick The zero-based tick index to query.
     * @return The effective tempo at [tick], in `TPS * 100`.
     * @see TempoChangeAPI
     */
    @TempoChangeAPI
    public fun getTempoAtTick(tick: Int): Int {
        val entry = _tempoChanges.floorEntry(tick)
        return if (entry != null) entry.value else tempo
    }
}
