package dev.ruipereira.opennbs

import java.util.Collections
import java.util.NavigableMap
import java.util.SortedMap
import java.util.TreeMap

/**
 * Represents a Note Block Song.
 *
 * @property name The name of the song.
 * @property version The NBS version.
 * @property author The author of the song.
 * @property originalAuthor The original author of the song.
 * @property description The description of the song.
 * @property length The length of the song in ticks.
 * @property tempo The tempo of the song (TPS * 100).
 * @property vanillaInstrumentCount The number of built-in instruments before custom instruments begin.
 * @property autoSaving Whether auto-saving is enabled.
 * @property autoSavingDuration The auto-saving duration in minutes.
 * @property timeSignature The time signature of the song.
 * @property minutesSpent The number of minutes spent working on the song.
 * @property leftClicks The number of left clicks.
 * @property rightClicks The number of right clicks.
 * @property noteBlocksAdded The number of note blocks added.
 * @property noteBlocksRemoved The number of note blocks removed.
 * @property sourceFile The source file name.
 * @property looping Whether the song should loop.
 * @property maxLoopCount The maximum number of loops.
 * @property loopStartTick The tick where the loop starts.
 * @property layers The layers of the song.
 * @property customInstruments The custom instruments of the song.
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
        require(layers.keys.all { it >= 0 }) { "Layer IDs must be non-negative" }
        require(customInstruments.size <= 255) { "Custom instrument count cannot exceed 255" }
    }

    /**
     * The number of layers in the song.
     */
    val layerCount: Int get() = layers.size

    /**
     * The number of custom instruments in the song.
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
            for ((tick, note) in layer.notes) {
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
     * A map of tick to tempo change value.
     *
     * This property is part of the experimental Tempo Change API.
     */
    @TempoChangeAPI
    val tempoChanges: Map<Int, Int> get() = _tempoChanges

    /**
     * Checks if the song has any tempo changes.
     *
     * This property is part of the experimental Tempo Change API.
     */
    @TempoChangeAPI
    val hasTempoChanger: Boolean get() = _tempoChanges.isNotEmpty()

    /**
     * Gets the tempo at a specific tick.
     *
     * This function is part of the experimental Tempo Change API.
     *
     * @param tick The tick to get the tempo at.
     * @return The tempo at the specified tick.
     */
    @TempoChangeAPI
    public fun getTempoAtTick(tick: Int): Int {
        return _tempoChanges.floorEntry(tick)?.value ?: tempo
    }
}
