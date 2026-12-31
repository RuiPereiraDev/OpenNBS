package dev.ruipereira.opennbs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SongTest {
    @Test
    fun `test default values`() {
        val song = Song(name = "Default")
        assertEquals(Version.V6, song.version)
        assertEquals("", song.author)
        assertEquals("", song.originalAuthor)
        assertEquals("", song.description)
        assertEquals(0, song.length)
        assertEquals(20, song.vanillaInstrumentCount)
        assertFalse(song.autoSaving)
        assertEquals(10, song.autoSavingDuration)
        assertEquals(4, song.timeSignature)
        assertEquals(0, song.minutesSpent)
        assertEquals(0, song.leftClicks)
        assertEquals(0, song.rightClicks)
        assertEquals(0, song.noteBlocksAdded)
        assertEquals(0, song.noteBlocksRemoved)
        assertEquals("", song.sourceFile)
        assertFalse(song.looping)
        assertEquals(0, song.maxLoopCount)
        assertEquals(0, song.loopStartTick)
        assertTrue(song.layers.isEmpty())
        assertTrue(song.customInstruments.isEmpty())
    }

    @Test
    fun `test default vanilla instrument count per version`() {
        assertEquals(20, Song(name = "V6", version = Version.V6).vanillaInstrumentCount)
        assertEquals(16, Song(name = "V5", version = Version.V5).vanillaInstrumentCount)
        assertEquals(16, Song(name = "V4", version = Version.V4).vanillaInstrumentCount)
        assertEquals(16, Song(name = "V3", version = Version.V3).vanillaInstrumentCount)
        assertEquals(16, Song(name = "V2", version = Version.V2).vanillaInstrumentCount)
        assertEquals(16, Song(name = "V1", version = Version.V1).vanillaInstrumentCount)
        assertEquals(16, Song(name = "Classic", version = Version.CLASSIC).vanillaInstrumentCount)
    }

    @Test
    fun `test song wire bound validations`() {
        assertFailsWith<IllegalArgumentException> { Song(name = "", length = -1) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", length = 65536) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", tempo = -1) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", tempo = 65536) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", vanillaInstrumentCount = -1) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", vanillaInstrumentCount = 256) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", autoSavingDuration = -1) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", autoSavingDuration = 256) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", timeSignature = -1) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", timeSignature = 256) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", maxLoopCount = -1) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", maxLoopCount = 256) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", loopStartTick = -1) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", loopStartTick = 65536) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", layers = mapOf(-1 to Layer(name = ""))) }
        assertFailsWith<IllegalArgumentException> { Song(name = "", layers = mapOf(65535 to Layer(name = ""))) }
        assertFailsWith<IllegalArgumentException> {
            Song(name = "", customInstruments = List(256) { Instrument(name = "Inst $it", file = "") })
        }
    }

    @Test
    @OptIn(TempoChangeAPI::class)
    fun `test song tempo changes`() {
        val resource = this::class.java.classLoader.getResourceAsStream("tempo.nbs")

        assertNotNull(resource)
        val song = OpenNBS.decode(resource)

        assertTrue(song.hasTempoChanger)
        assertEquals(1000, song.getTempoAtTick(-1))
        assertEquals(2000, song.getTempoAtTick(0))
        assertEquals(4000, song.getTempoAtTick(20))
        assertEquals(666, song.getTempoAtTick(80))
        assertEquals(666, song.getTempoAtTick(100))
    }

    @Test
    @OptIn(TempoChangeAPI::class)
    fun `test song no tempo change inst`() {
        val resource = this::class.java.classLoader.getResourceAsStream("tempo.nbs")

        assertNotNull(resource)
        val song = OpenNBS.decode(resource).copy(customInstruments = emptyList())

        assertFalse(song.hasTempoChanger)
        assertTrue(song.tempoChanges.isEmpty())
        assertEquals(1000, song.getTempoAtTick(0))
    }

    @Test
    @OptIn(TempoChangeAPI::class)
    fun `test tempo changes unmodifiable and deterministic tie breaking`() {
        val tempoChanger = Instrument(name = Instrument.TEMPO_CHANGER_INSTRUMENT_NAME, file = "")
        val reverseInsertedLayers = linkedMapOf(
            2 to Layer(name = "High", notes = mapOf(5 to Note(instrument = 20, pitch = 600))),
            0 to Layer(name = "Low", notes = mapOf(5 to Note(instrument = 20, pitch = 300)))
        )
        val song = Song(
            name = "Tie Break",
            version = Version.V6,
            layers = reverseInsertedLayers,
            customInstruments = listOf(tempoChanger)
        )

        assertEquals(mapOf(5 to 4000), song.tempoChanges)
        assertEquals(4000, song.getTempoAtTick(5))

        @Suppress("UNCHECKED_CAST")
        val mutable = song.tempoChanges as MutableMap<Int, Int>
        assertFailsWith<UnsupportedOperationException> {
            mutable[10] = 500
        }
    }

    @Test
    @OptIn(TempoChangeAPI::class)
    fun `test tempo changes ignores out of bounds custom instrument index`() {
        val tempoChanger = Instrument(name = Instrument.TEMPO_CHANGER_INSTRUMENT_NAME, file = "")
        val song = Song(
            name = "Out Of Bounds Inst",
            version = Version.V6,
            vanillaInstrumentCount = 20,
            layers = mapOf(
                0 to Layer(
                    name = "Layer 0",
                    notes = mapOf(
                        0 to Note(instrument = 20, pitch = 300),
                        5 to Note(instrument = 21, pitch = 600),
                        10 to Note(instrument = 0, pitch = 600)
                    )
                )
            ),
            customInstruments = listOf(tempoChanger)
        )

        assertTrue(song.hasTempoChanger)
        assertEquals(mapOf(0 to 2000), song.tempoChanges)
        assertEquals(2000, song.getTempoAtTick(5))
        assertEquals(2000, song.getTempoAtTick(10))
    }
}
