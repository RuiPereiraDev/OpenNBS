package dev.ruipereira.opennbs

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Path
import java.util.Collections
import java.util.SortedMap
import java.util.TreeMap
import kotlin.io.path.inputStream
import kotlin.io.path.isRegularFile
import kotlin.io.path.notExists
import kotlin.io.path.outputStream

/**
 * Utility functions for decoding and encoding Note Block Song (`.nbs`) files.
 *
 * Supports all NBS format versions from [Version.CLASSIC] through [Version.V6], handling the structural differences in
 * headers, notes, layers, and custom instruments across format revisions.
 */
public object OpenNBS {
    /** The maximum allowed length for strings to prevent memory exhaustion during parsing. */
    private const val MAX_STRING_LENGTH = 16384

    /** Shared empty layer used to pad sparse layer indices during encoding. */
    private val EMPTY_LAYER = Layer(name = "")

    /**
     * Decodes a [Song] from the `.nbs` file at [path].
     *
     * @param path The path to the `.nbs` file to read.
     * @return The decoded [Song] with unmodifiable, index-sorted collections.
     * @throws IllegalArgumentException if [path] is not a regular file or the file contains invalid or unsupported NBS
     * data.
     * @throws EOFException if the file ends unexpectedly.
     * @throws IOException if an I/O error occurs while reading the file.
     */
    @JvmStatic
    public fun decodeFromFile(path: Path): Song {
        require(path.isRegularFile()) { "The specified path must be a regular file" }
        path.inputStream().buffered().use { inputStream -> return decode(inputStream) }
    }

    /**
     * Decodes a [Song] from raw `.nbs` [bytes].
     *
     * @param bytes The raw `.nbs` byte array.
     * @return The decoded [Song] with unmodifiable, index-sorted collections.
     * @throws EOFException if [bytes] ends unexpectedly.
     * @throws IllegalArgumentException if [bytes] contains invalid or unsupported NBS data.
     */
    @JvmStatic
    public fun decodeFromByteArray(bytes: ByteArray): Song {
        return decode(ByteArrayInputStream(bytes))
    }

    /**
     * Decodes a [Song] from an NBS [inputStream].
     *
     * Automatically detects whether the stream uses [Version.CLASSIC] (first two bytes represent the song length) or a
     * versioned format ([Version.V1] through [Version.V6], where the first two bytes are `0`). Optional layer and
     * custom instrument sections are handled gracefully if omitted, and the returned [Song] uses unmodifiable,
     * index-sorted collections. The caller remains responsible for closing [inputStream].
     *
     * @param inputStream The stream to read `.nbs` data from.
     * @return The decoded [Song].
     * @throws EOFException if [inputStream] ends unexpectedly.
     * @throws IllegalArgumentException if the stream contains invalid or unsupported NBS data.
     * @throws IOException if an I/O error occurs while reading from [inputStream].
     */
    @JvmStatic
    public fun decode(inputStream: InputStream): Song {
        val firstTwoBytes = inputStream.readUnsignedShort()

        val version = if (firstTwoBytes == 0) {
            val version = Version.fromInt(inputStream.readByte())
            require(version != null) { "Invalid or unsupported OpenNBS version" }
            version
        } else Version.CLASSIC

        val vanillaInstrumentCount = if (version >= Version.V1) inputStream.readByte() else 16
        var length = if (version >= Version.V3) inputStream.readUnsignedShort() else firstTwoBytes

        val layerCount = inputStream.readUnsignedShort()

        // Read Standard Header Information
        val name = inputStream.readString()
        val author = inputStream.readString()
        val originalAuthor = inputStream.readString()
        val description = inputStream.readString()
        val tempo = inputStream.readUnsignedShort()
        val autoSaving = inputStream.readBoolean()
        val autoSavingDuration = inputStream.readByte()
        val timeSignature = inputStream.readByte()
        val minutesSpent = inputStream.readInt()
        val leftClicks = inputStream.readInt()
        val rightClicks = inputStream.readInt()
        val noteBlocksAdded = inputStream.readInt()
        val noteBlocksRemoved = inputStream.readInt()
        val sourceFile = inputStream.readString()

        // Read Loop Settings (Introduced in V4)
        val looping = if (version >= Version.V4) inputStream.readBoolean() else false
        val maxLoopCount = if (version >= Version.V4) inputStream.readByte() else 0
        val loopStartTick = if (version >= Version.V4) inputStream.readUnsignedShort() else 0

        // Read Notes using the jump system
        val layerNotesMap = mutableMapOf<Int, TreeMap<Int, Note>>()

        var tick = -1
        while (true) {
            val jumpsToNextTick = inputStream.readUnsignedShort()
            if (jumpsToNextTick == 0) break // End of notes
            tick += jumpsToNextTick
            require(tick >= 0) { "Tick index overflowed" }

            var layer = -1
            while (true) {
                val jumpsToNextLayer = inputStream.readUnsignedShort()
                if (jumpsToNextLayer == 0) break // End of notes in this tick
                layer += jumpsToNextLayer
                require(layer >= 0) { "Layer index overflowed" }

                val note = if (version >= Version.V4) Note(
                    instrument = inputStream.readByte(),
                    key = inputStream.readByte(),
                    volume = inputStream.readByte(),
                    panning = inputStream.readByte(),
                    pitch = inputStream.readSignedShort()
                ) else Note(
                    instrument = inputStream.readByte(),
                    key = inputStream.readByte()
                )
                layerNotesMap.getOrPut(layer) { TreeMap() }[tick] = note
            }
        }

        // V1 and V2 files length wasn't explicitly defined in the header
        if (version > Version.CLASSIC && version < Version.V3) {
            length = maxOf(tick, 0)
        }

        // Read Layers (Optional Part 3)
        val layers = TreeMap<Int, Layer>()
        var reachedEofBeforePart3 = false
        if (layerCount > 0) {
            val firstByte = inputStream.read()
            if (firstByte == -1) {
                reachedEofBeforePart3 = true
                repeat(layerCount) { layer ->
                    val notes = layerNotesMap[layer]?.let { Collections.unmodifiableSortedMap(it) } ?: emptyMap()
                    layers[layer] = Layer(name = "", notes = notes)
                }
            } else {
                repeat(layerCount) { layer ->
                    val layerName = if (layer == 0) {
                        inputStream.readStringWithFirstByte(firstByte)
                    } else {
                        inputStream.readString()
                    }
                    val notes = layerNotesMap[layer]?.let { Collections.unmodifiableSortedMap(it) } ?: emptyMap()
                    layers[layer] = Layer(
                        name = layerName,
                        isLocked = if (version >= Version.V4) inputStream.readBoolean() else false,
                        volume = inputStream.readByte(),
                        panning = if (version >= Version.V2) inputStream.readByte() else 100,
                        notes = notes
                    )
                }
            }
        }

        // Fallback: preserve notes on layer indices not covered by the header layer count
        for ((layer, notes) in layerNotesMap) {
            if (layer !in layers) {
                layers[layer] = Layer(name = "", notes = Collections.unmodifiableSortedMap(notes))
            }
        }

        // Read Custom Instruments (Optional Part 4)
        val customInstruments = mutableListOf<Instrument>()
        if (!reachedEofBeforePart3) {
            val customInstrumentCount = inputStream.read()
            if (customInstrumentCount != -1) {
                repeat(customInstrumentCount) {
                    customInstruments.add(
                        Instrument(
                            name = inputStream.readString(),
                            file = inputStream.readString(),
                            key = inputStream.readByte(),
                            pressPianoKey = inputStream.readBoolean()
                        )
                    )
                }
            }
        }

        return Song(
            name, version, author, originalAuthor, description, length, tempo,
            vanillaInstrumentCount, autoSaving, autoSavingDuration, timeSignature,
            minutesSpent, leftClicks, rightClicks, noteBlocksAdded, noteBlocksRemoved,
            sourceFile, looping, maxLoopCount, loopStartTick,
            Collections.unmodifiableSortedMap(layers),
            Collections.unmodifiableList(customInstruments)
        )
    }

    /**
     * Encodes [song] into the `.nbs` file at [path] using the target NBS [version].
     *
     * @param song The [Song] to encode.
     * @param path The destination path for the `.nbs` file. Must either not exist or be a regular file.
     * @param version The target NBS format [Version]. Defaults to [Song.version].
     * @throws IllegalArgumentException if [path] exists and is not a regular file, or if encoded values exceed NBS
     * binary format bounds.
     * @throws IOException if an I/O error occurs while writing the file.
     */
    @JvmStatic
    @JvmOverloads
    public fun encodeToFile(song: Song, path: Path, version: Version = song.version) {
        require(path.notExists() || path.isRegularFile()) {
            "The specified path must not be a directory or special file"
        }
        path.outputStream().buffered().use { outputStream -> encode(song, outputStream, version) }
    }

    /**
     * Encodes [song] into a raw `.nbs` [ByteArray] using the target NBS [version].
     *
     * @param song The [Song] to encode.
     * @param version The target NBS format [Version]. Defaults to [Song.version].
     * @return The encoded `.nbs` bytes.
     * @throws IllegalArgumentException if encoded values exceed NBS binary format bounds.
     */
    @JvmStatic
    @JvmOverloads
    public fun encodeToByteArray(song: Song, version: Version = song.version): ByteArray {
        val outputStream = ByteArrayOutputStream()
        encode(song, outputStream, version)
        return outputStream.toByteArray()
    }

    /**
     * Encodes [song] into an [outputStream] using the target NBS [version].
     *
     * When encoding to an older [version], fields not supported by that revision (such as looping, layer locking,
     * panning, or note pitch) are omitted. Sparse layer indices are padded with empty default layers, and the encoded
     * song length automatically extends to cover the last note tick. [Version.CLASSIC] requires an effective song
     * length of at least `1`. The caller remains responsible for closing [outputStream].
     *
     * @param song The [Song] to encode.
     * @param outputStream The stream to write `.nbs` data to.
     * @param version The target NBS format [Version]. Defaults to [Song.version].
     * @throws IllegalArgumentException if encoded values exceed NBS binary format bounds (including length `0` when
     * encoding as [Version.CLASSIC]).
     * @throws IOException if an I/O error occurs while writing to [outputStream].
     */
    @JvmStatic
    @JvmOverloads
    public fun encode(song: Song, outputStream: OutputStream, version: Version = song.version) {
        val sortedLayers = song.layers as? SortedMap ?: song.layers.toSortedMap()

        // Group notes by tick; iterating sortedLayers guarantees ascending layerId per tick
        val notesByTick = TreeMap<Int, MutableList<Pair<Int, Note>>>()
        for ((layerId, layer) in sortedLayers) {
            for ((tick, note) in layer.notes) {
                notesByTick.getOrPut(tick) { mutableListOf() }.add(layerId to note)
            }
        }

        val maxNoteTick = if (notesByTick.isEmpty()) 0 else notesByTick.lastKey()
        val effectiveLength = maxOf(song.length, maxNoteTick)
        require(effectiveLength in 0..65535) {
            "Encoded song length must be between 0 and 65535, got $effectiveLength"
        }
        require(version != Version.CLASSIC || effectiveLength > 0) {
            "Classic NBS format cannot encode a song with length 0"
        }

        val effectiveLayerCount = if (sortedLayers.isEmpty()) 0 else sortedLayers.lastKey() + 1
        require(effectiveLayerCount in 0..65535) {
            "Encoded layer count must be between 0 and 65535, got $effectiveLayerCount"
        }

        if (version >= Version.V1) {
            outputStream.writeShort(0)
            outputStream.writeByte(version.asInt)
            outputStream.writeByte(song.vanillaInstrumentCount)
            if (version >= Version.V3) outputStream.writeShort(effectiveLength)
        } else outputStream.writeShort(effectiveLength)

        // Write Standard Header Information
        outputStream.writeShort(effectiveLayerCount)
        outputStream.writeString(song.name)
        outputStream.writeString(song.author)
        outputStream.writeString(song.originalAuthor)
        outputStream.writeString(song.description)
        outputStream.writeShort(song.tempo)
        outputStream.writeBoolean(song.autoSaving)
        outputStream.writeByte(song.autoSavingDuration)
        outputStream.writeByte(song.timeSignature)
        outputStream.writeInt(song.minutesSpent)
        outputStream.writeInt(song.leftClicks)
        outputStream.writeInt(song.rightClicks)
        outputStream.writeInt(song.noteBlocksAdded)
        outputStream.writeInt(song.noteBlocksRemoved)
        outputStream.writeString(song.sourceFile)

        // Write Loop Settings (Introduced in V4)
        if (version >= Version.V4) {
            outputStream.writeBoolean(song.looping)
            outputStream.writeByte(song.maxLoopCount)
            outputStream.writeShort(song.loopStartTick)
        }

        // Write Notes using the jump system
        var lastTick = -1
        for ((tick, notesInTick) in notesByTick) {
            val tickJump = tick - lastTick
            require(tickJump in 1..65535) { "Tick jump out of range (1..65535): $tickJump" }
            outputStream.writeShort(tickJump)
            lastTick = tick

            var lastLayerId = -1
            for ((layerId, note) in notesInTick) {
                val layerJump = layerId - lastLayerId
                require(layerJump in 1..65535) { "Layer jump out of range (1..65535): $layerJump" }
                outputStream.writeShort(layerJump)
                lastLayerId = layerId

                outputStream.writeByte(note.instrument)
                outputStream.writeByte(note.key)
                if (version >= Version.V4) {
                    outputStream.writeByte(note.volume)
                    outputStream.writeByte(note.panning)
                    outputStream.writeShort(note.pitch)
                }
            }

            outputStream.writeShort(0) // Tick-layer jump terminator
        }
        outputStream.writeShort(0) // Total note data terminator

        // Write Layers, padding any sparse layer ID gaps with empty default layers
        for (layerId in 0 until effectiveLayerCount) {
            val layer = sortedLayers[layerId] ?: EMPTY_LAYER
            outputStream.writeString(layer.name)
            if (version >= Version.V4) outputStream.writeBoolean(layer.isLocked)
            outputStream.writeByte(layer.volume)
            if (version >= Version.V2) outputStream.writeByte(layer.panning)
        }

        // Write Custom Instruments
        if (song.customInstrumentCount > 0) {
            outputStream.writeByte(song.customInstrumentCount)
            for ((name, file, key, pressPianoKey) in song.customInstruments) {
                outputStream.writeString(name)
                outputStream.writeString(file)
                outputStream.writeByte(key)
                outputStream.writeBoolean(pressPianoKey)
            }
        }
    }

    private fun InputStream.readByte(): Int {
        val b = read()
        if (b == -1) throw EOFException("Unexpected end of NBS stream")
        return b
    }

    private fun OutputStream.writeByte(value: Int) {
        write(value)
    }

    private fun InputStream.readUnsignedShort(): Int {
        val b1 = readByte()
        val b2 = readByte()
        return b1 or (b2 shl 8)
    }

    private fun InputStream.readSignedShort(): Int {
        return readUnsignedShort().toShort().toInt()
    }

    private fun OutputStream.writeShort(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
    }

    private fun InputStream.readInt(): Int {
        val b1 = readByte()
        val b2 = readByte()
        val b3 = readByte()
        val b4 = readByte()
        return (b4 shl 24) or (b3 shl 16) or (b2 shl 8) or b1
    }

    private fun OutputStream.writeInt(value: Int) {
        write(value and 0xFF)
        write((value shr 8) and 0xFF)
        write((value shr 16) and 0xFF)
        write((value shr 24) and 0xFF)
    }

    private fun InputStream.readBoolean(): Boolean {
        return readByte() != 0
    }

    private fun OutputStream.writeBoolean(value: Boolean) {
        writeByte(if (value) 1 else 0)
    }

    private fun InputStream.readString(): String {
        return readStringBody(readInt())
    }

    private fun InputStream.readStringWithFirstByte(firstByte: Int): String {
        val b2 = readByte()
        val b3 = readByte()
        val b4 = readByte()
        val length = (b4 shl 24) or (b3 shl 16) or (b2 shl 8) or firstByte
        return readStringBody(length)
    }

    private fun InputStream.readStringBody(length: Int): String {
        require(length >= 0) { "Negative string length: $length" }
        require(length <= MAX_STRING_LENGTH) { "String too long: $length" }
        if (length == 0) return ""

        val bytes = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val count = read(bytes, offset, length - offset)
            if (count < 0) throw EOFException("Unexpected end of NBS stream while reading string")
            offset += count
        }
        return String(bytes, Charsets.UTF_8)
    }

    private fun OutputStream.writeString(value: String) {
        val bytes = value.toByteArray(Charsets.UTF_8)
        writeInt(bytes.size)
        write(bytes)
    }
}
