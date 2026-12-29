package dev.ruipereira.opennbs

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.EOFException
import java.io.FilterInputStream
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OpenNBSTest {
    val testSong = Song(
        name = "Test Song",
        author = "Test Author",
        originalAuthor = "Test Original Author",
        description = "Test Description",
        length = 10,
        tempo = 500,
        vanillaInstrumentCount = 10,
        autoSaving = true,
        autoSavingDuration = 5,
        timeSignature = 3,
        minutesSpent = 100,
        leftClicks = 200,
        rightClicks = 300,
        noteBlocksAdded = 50,
        noteBlocksRemoved = 10,
        sourceFile = "test.mid",
        looping = true,
        maxLoopCount = 10,
        loopStartTick = 1,
        layers = mapOf(
            0 to Layer(
                name = "Layer 1", isLocked = true, volume = 50, panning = 150, notes = mapOf(
                    0 to Note(instrument = 1, key = 46, volume = 90, panning = 200, pitch = 600)
                )
            ),
            1 to Layer(
                name = "Layer 2", notes = mapOf(
                    10 to Note(instrument = 10)
                )
            )
        ),
        customInstruments = listOf(
            Instrument(name = "Test Inst", file = "test.ogg", key = 45, pressPianoKey = true)
        )
    )

    @Test
    fun `test encode and decode V6`() {
        val originalSong = testSong.copy(version = Version.V6, vanillaInstrumentCount = 20)

        val decodedSong = encodeAndDecode(originalSong)
        assertEquals(originalSong, decodedSong)
        assertEquals(20, decodedSong.vanillaInstrumentCount)
    }

    @Test
    fun `test encode and decode V5`() {
        val originalSong = testSong.copy(version = Version.V5)

        val decodedSong = encodeAndDecode(originalSong)
        assertEquals(originalSong, decodedSong)
    }

    @Test
    fun `test encode and decode V4`() {
        val originalSong = testSong.copy(version = Version.V4)

        val decodedSong = encodeAndDecode(originalSong)
        assertEquals(originalSong, decodedSong)
    }

    @Test
    fun `test encode and decode V3`() {
        val originalSong = testSong.copy(version = Version.V3)

        val decodedSong = encodeAndDecode(originalSong)
        assertEquals(originalSong.name, decodedSong.name)
        assertEquals(originalSong.version, decodedSong.version)
        assertEquals(originalSong.length, decodedSong.length)
        assertEquals(originalSong.customInstruments, decodedSong.customInstruments)

        // V3 does not support song looping, maxLoopCount, loopStartTick
        assertEquals(originalSong.vanillaInstrumentCount, decodedSong.vanillaInstrumentCount)
        assertEquals(false, decodedSong.looping)
        assertEquals(0, decodedSong.maxLoopCount)
        assertEquals(0, decodedSong.loopStartTick)

        // V3 does not support layer isLocked
        assertEquals(originalSong.layers[0]?.name, decodedSong.layers[0]?.name)
        assertEquals(false, decodedSong.layers[0]?.isLocked)
        assertEquals(originalSong.layers[0]?.panning, decodedSong.layers[0]?.panning)

        // V3 does not support note volume, panning, pitch
        assertEquals(originalSong.layers[0]?.notes[0]?.instrument, decodedSong.layers[0]?.notes[0]?.instrument)
        assertEquals(100, decodedSong.layers[0]?.notes[0]?.volume)
        assertEquals(100, decodedSong.layers[0]?.notes[0]?.panning)
        assertEquals(0, decodedSong.layers[0]?.notes[0]?.pitch)
    }

    @Test
    fun `test encode and decode V2`() {
        val originalSong = testSong.copy(version = Version.V2)

        val decodedSong = encodeAndDecode(originalSong)
        assertEquals(originalSong.name, decodedSong.name)
        assertEquals(originalSong.version, decodedSong.version)
        assertEquals(originalSong.length, decodedSong.length)
        assertEquals(originalSong.customInstruments, decodedSong.customInstruments)

        // V2 does not support song looping, maxLoopCount, loopStartTick
        assertEquals(originalSong.vanillaInstrumentCount, decodedSong.vanillaInstrumentCount)
        assertEquals(false, decodedSong.looping)
        assertEquals(0, decodedSong.maxLoopCount)
        assertEquals(0, decodedSong.loopStartTick)

        // V2 does not support layer isLocked
        assertEquals(originalSong.layers[0]?.name, decodedSong.layers[0]?.name)
        assertEquals(false, decodedSong.layers[0]?.isLocked)
        assertEquals(originalSong.layers[0]?.panning, decodedSong.layers[0]?.panning)

        // V2 does not support note volume, panning, pitch
        assertEquals(originalSong.layers[0]?.notes[0]?.instrument, decodedSong.layers[0]?.notes[0]?.instrument)
        assertEquals(100, decodedSong.layers[0]?.notes[0]?.volume)
        assertEquals(100, decodedSong.layers[0]?.notes[0]?.panning)
        assertEquals(0, decodedSong.layers[0]?.notes[0]?.pitch)
    }

    @Test
    fun `test encode and decode V1`() {
        val originalSong = testSong.copy(version = Version.V1)

        val decodedSong = encodeAndDecode(originalSong)
        assertEquals(originalSong.name, decodedSong.name)
        assertEquals(originalSong.version, decodedSong.version)
        assertEquals(originalSong.length, decodedSong.length)
        assertEquals(originalSong.customInstruments, decodedSong.customInstruments)

        // V1 does not support song looping, maxLoopCount, loopStartTick
        assertEquals(originalSong.vanillaInstrumentCount, decodedSong.vanillaInstrumentCount)
        assertEquals(false, decodedSong.looping)
        assertEquals(0, decodedSong.maxLoopCount)
        assertEquals(0, decodedSong.loopStartTick)

        // V1 does not support layer isLocked, panning
        assertEquals(originalSong.layers[0]?.name, decodedSong.layers[0]?.name)
        assertEquals(false, decodedSong.layers[0]?.isLocked)
        assertEquals(100, decodedSong.layers[0]?.panning)

        // V1 does not support note volume, panning, pitch
        assertEquals(originalSong.layers[0]?.notes[0]?.instrument, decodedSong.layers[0]?.notes[0]?.instrument)
        assertEquals(100, decodedSong.layers[0]?.notes[0]?.volume)
        assertEquals(100, decodedSong.layers[0]?.notes[0]?.panning)
        assertEquals(0, decodedSong.layers[0]?.notes[0]?.pitch)
    }

    @Test
    fun `test encode and decode classic`() {
        val originalSong = testSong.copy(version = Version.CLASSIC)

        val decodedSong = encodeAndDecode(originalSong)
        assertEquals(originalSong.name, decodedSong.name)
        assertEquals(originalSong.version, decodedSong.version)
        assertEquals(originalSong.length, decodedSong.length)
        assertEquals(originalSong.customInstruments, decodedSong.customInstruments)

        // Classic does not support song vanillaInstrumentCount, looping, maxLoopCount, loopStartTick
        assertEquals(16, decodedSong.vanillaInstrumentCount)
        assertEquals(false, decodedSong.looping)
        assertEquals(0, decodedSong.maxLoopCount)
        assertEquals(0, decodedSong.loopStartTick)

        // Classic does not support layer isLocked, panning
        assertEquals(originalSong.layers[0]?.name, decodedSong.layers[0]?.name)
        assertEquals(false, decodedSong.layers[0]?.isLocked)
        assertEquals(100, decodedSong.layers[0]?.panning)

        // Classic does not support note volume, panning, pitch
        assertEquals(originalSong.layers[0]?.notes[0]?.instrument, decodedSong.layers[0]?.notes[0]?.instrument)
        assertEquals(100, decodedSong.layers[0]?.notes[0]?.volume)
        assertEquals(100, decodedSong.layers[0]?.notes[0]?.panning)
        assertEquals(0, decodedSong.layers[0]?.notes[0]?.pitch)
    }

    @Test
    fun `test negative and extreme note pitch round trip`() {
        val originalSong = Song(
            name = "Pitch Test",
            version = Version.V6,
            length = 2,
            layers = mapOf(
                0 to Layer(
                    name = "Layer 0",
                    notes = mapOf(
                        0 to Note(instrument = 0, pitch = -600),
                        1 to Note(instrument = 0, pitch = Short.MIN_VALUE.toInt()),
                        2 to Note(instrument = 0, pitch = Short.MAX_VALUE.toInt())
                    )
                )
            )
        )

        val decodedSong = encodeAndDecode(originalSong)
        assertEquals(-600, decodedSong.layers[0]?.notes?.get(0)?.pitch)
        assertEquals(Short.MIN_VALUE.toInt(), decodedSong.layers[0]?.notes?.get(1)?.pitch)
        assertEquals(Short.MAX_VALUE.toInt(), decodedSong.layers[0]?.notes?.get(2)?.pitch)
    }

    @Test
    fun `test byte array helpers and version downgrade`() {
        val originalSong = testSong.copy(version = Version.V6, vanillaInstrumentCount = 20)
        val encodedV6 = OpenNBS.encodeToByteArray(originalSong)
        assertEquals(originalSong, OpenNBS.decodeFromByteArray(encodedV6))

        val encodedV3 = OpenNBS.encodeToByteArray(originalSong, Version.V3)
        val decodedV3 = OpenNBS.decodeFromByteArray(encodedV3)
        assertEquals(Version.V3, decodedV3.version)
        assertEquals(false, decodedV3.looping)
        assertEquals(0, decodedV3.layers[0]?.notes?.get(0)?.pitch)
    }

    @Test
    fun `test encode to non existent file and explicit version`() {
        val tempDir = Files.createTempDirectory("opennbs_new_file")
        val targetFile = tempDir.resolve("created.nbs")
        try {
            val originalSong = testSong.copy(version = Version.V6, vanillaInstrumentCount = 20)
            OpenNBS.encodeToFile(originalSong, targetFile)
            assertTrue(Files.exists(targetFile))
            assertEquals(originalSong, OpenNBS.decodeFromFile(targetFile))

            OpenNBS.encodeToFile(originalSong, targetFile, Version.V3)
            val downgraded = OpenNBS.decodeFromFile(targetFile)
            assertEquals(Version.V3, downgraded.version)
            assertEquals(false, downgraded.layers[0]?.isLocked)
        } finally {
            Files.deleteIfExists(targetFile)
            Files.deleteIfExists(tempDir)
        }
    }

    @Test
    fun `test notes past declared length auto extend length`() {
        val originalSong = Song(
            name = "Extended Length",
            version = Version.V6,
            length = 0,
            layers = mapOf(
                0 to Layer(name = "Main", notes = mapOf(42 to Note(instrument = 0, key = 50)))
            )
        )

        val decodedSong = OpenNBS.decodeFromByteArray(OpenNBS.encodeToByteArray(originalSong))
        assertEquals(42, decodedSong.length)
        assertEquals(Note(instrument = 0, key = 50), decodedSong.layers[0]?.notes?.get(42))
    }

    @Test
    fun `test sparse layer ids pad gaps and preserve notes`() {
        val originalSong = Song(
            name = "Sparse Layers",
            version = Version.V6,
            length = 5,
            layers = mapOf(
                0 to Layer(name = "First", notes = mapOf(0 to Note(instrument = 0))),
                5 to Layer(name = "Sixth", isLocked = true, volume = 80, notes = mapOf(5 to Note(instrument = 1, key = 60)))
            )
        )

        val decodedSong = OpenNBS.decodeFromByteArray(OpenNBS.encodeToByteArray(originalSong))
        assertEquals(6, decodedSong.layerCount)
        assertEquals("First", decodedSong.layers[0]?.name)
        assertEquals("", decodedSong.layers[1]?.name)
        assertEquals("Sixth", decodedSong.layers[5]?.name)
        assertEquals(true, decodedSong.layers[5]?.isLocked)
        assertEquals(80, decodedSong.layers[5]?.volume)
        assertEquals(Note(instrument = 1, key = 60), decodedSong.layers[5]?.notes?.get(5))
    }

    @Test
    fun `test classic zero effective length rejected`() {
        val emptyClassic = Song(name = "Empty Classic", version = Version.CLASSIC, length = 0)
        assertFailsWith<IllegalArgumentException> {
            OpenNBS.encodeToByteArray(emptyClassic)
        }
    }

    @Test
    fun `test empty v1 and v2 songs decode length zero`() {
        for (version in listOf(Version.V1, Version.V2)) {
            val emptySong = Song(name = "Empty $version", version = version, length = 0)
            val decoded = OpenNBS.decodeFromByteArray(OpenNBS.encodeToByteArray(emptySong))
            assertEquals(version, decoded.version)
            assertEquals(0, decoded.length)
        }
    }

    @Test
    fun `test truncated streams throw EOFException`() {
        val fullBytes = OpenNBS.encodeToByteArray(testSong.copy(version = Version.V6, vanillaInstrumentCount = 20))

        // Truncated header
        assertFailsWith<EOFException> {
            OpenNBS.decodeFromByteArray(fullBytes.copyOf(5))
        }
        // Truncated mid-string (inside song name)
        assertFailsWith<EOFException> {
            OpenNBS.decodeFromByteArray(fullBytes.copyOf(16))
        }
        // Truncated mid-Part-4 (inside custom instrument section)
        assertFailsWith<EOFException> {
            OpenNBS.decodeFromByteArray(fullBytes.copyOf(fullBytes.size - 3))
        }

        // Truncated mid-note stream
        val noteHeaderOnly = buildMinimalV6Header(layerCount = 0).toMutableList().apply {
            add(0x01); add(0x00) // tick jump = 1
        }.toByteArray()
        assertFailsWith<EOFException> {
            OpenNBS.decodeFromByteArray(noteHeaderOnly)
        }

        // Truncated mid-Part-3 (layer name length started, body missing)
        val truncatedLayer = buildMinimalV6Header(layerCount = 1).toMutableList().apply {
            add(0x00); add(0x00) // end of notes
            add(0x04); add(0x00); add(0x00); add(0x00) // layer name length = 4
            add(0x41) // only 1 byte of layer name
        }.toByteArray()
        assertFailsWith<EOFException> {
            OpenNBS.decodeFromByteArray(truncatedLayer)
        }
    }

    @Test
    fun `test malformed header and string lengths throw IllegalArgumentException`() {
        // Unsupported version byte 7
        val invalidVersion = byteArrayOf(0x00, 0x00, 0x07)
        assertFailsWith<IllegalArgumentException> {
            OpenNBS.decodeFromByteArray(invalidVersion)
        }

        // Negative string length for song name (-1 = 0xFFFFFFFF)
        val negativeStringLen = byteArrayOf(
            0x00, 0x00, 0x06, 0x14, 0x00, 0x00, 0x00, 0x00,
            0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte()
        )
        assertFailsWith<IllegalArgumentException> {
            OpenNBS.decodeFromByteArray(negativeStringLen)
        }

        // Oversized string length (> 16384 = 20000 = 0x00004E20)
        val oversizedStringLen = byteArrayOf(
            0x00, 0x00, 0x06, 0x14, 0x00, 0x00, 0x00, 0x00,
            0x20, 0x4E, 0x00, 0x00
        )
        assertFailsWith<IllegalArgumentException> {
            OpenNBS.decodeFromByteArray(oversizedStringLen)
        }
    }

    @Test
    fun `test decode custom instruments when available returns zero`() {
        val originalSong = testSong.copy(version = Version.V6, vanillaInstrumentCount = 20)
        val bytes = OpenNBS.encodeToByteArray(originalSong)
        val zeroAvailableStream = object : FilterInputStream(ByteArrayInputStream(bytes)) {
            override fun available(): Int = 0
        }

        val decodedSong = OpenNBS.decode(zeroAvailableStream)
        assertEquals(originalSong.customInstruments, decodedSong.customInstruments)
    }

    @Test
    fun `test optional part 3 omitted preserves notes with default layers`() {
        val bytes = buildMinimalV6Header(layerCount = 2).toMutableList().apply {
            add(0x01); add(0x00) // tick jump 1 -> tick 0
            add(0x01); add(0x00) // layer jump 1 -> layer 0
            add(0x02); add(0x2D); add(0x64); add(0x64); add(0x00); add(0x00) // inst=2, key=45, vol=100, pan=100, pitch=0
            add(0x00); add(0x00) // end of tick
            add(0x00); add(0x00) // end of notes
            // EOF right before Part 3
        }.toByteArray()

        val decoded = OpenNBS.decodeFromByteArray(bytes)
        assertEquals(2, decoded.layerCount)
        assertEquals("", decoded.layers[0]?.name)
        assertEquals("", decoded.layers[1]?.name)
        assertEquals(Note(instrument = 2, key = 45), decoded.layers[0]?.notes?.get(0))
    }

    @Test
    fun `test notes beyond header layer count preserved in fallback layers`() {
        val bytes = buildMinimalV6Header(layerCount = 1).toMutableList().apply {
            add(0x01); add(0x00) // tick jump 1 -> tick 0
            add(0x03); add(0x00) // layer jump 3 -> layer 2 (>= layerCount 1)
            add(0x01); add(0x30); add(0x50); add(0x64); add(0x00); add(0x00)
            add(0x00); add(0x00) // end of tick
            add(0x00); add(0x00) // end of notes
            // Part 3 for layer 0 only
            add(0x00); add(0x00); add(0x00); add(0x00) // name = ""
            add(0x00) // locked = false
            add(0x64) // volume = 100
            add(0x64) // panning = 100
        }.toByteArray()

        val decoded = OpenNBS.decodeFromByteArray(bytes)
        assertEquals(2, decoded.layerCount)
        assertEquals(Note(instrument = 1, key = 48, volume = 80), decoded.layers[2]?.notes?.get(0))
    }

    @Test
    fun `test decoded collections are unmodifiable`() {
        val decoded = OpenNBS.decodeFromByteArray(
            OpenNBS.encodeToByteArray(testSong.copy(version = Version.V6, vanillaInstrumentCount = 20))
        )

        @Suppress("UNCHECKED_CAST")
        assertFailsWith<UnsupportedOperationException> {
            (decoded.layers as MutableMap<Int, Layer>)[99] = Layer(name = "Nope")
        }
        @Suppress("UNCHECKED_CAST")
        assertFailsWith<UnsupportedOperationException> {
            (decoded.layers[0]!!.notes as MutableMap<Int, Note>)[99] = Note(instrument = 0)
        }
        @Suppress("UNCHECKED_CAST")
        assertFailsWith<UnsupportedOperationException> {
            (decoded.customInstruments as MutableList<Instrument>).add(Instrument(name = "Nope", file = ""))
        }
    }

    @Test
    fun `test file operations`() {
        val tempFile = Files.createTempFile("test_song", ".nbs")
        try {
            val originalSong = Song(name = "File Test")
            OpenNBS.encodeToFile(originalSong, tempFile)
            val decodedSong = OpenNBS.decodeFromFile(tempFile)
            assertEquals(originalSong, decodedSong)
        } finally {
            Files.deleteIfExists(tempFile)
        }
    }

    @Test
    fun `test directory operations`() {
        val tempDir = Files.createTempDirectory("test_song")
        assertFailsWith<IllegalArgumentException> {
            val song = Song(name = "Dir Test")
            OpenNBS.encodeToFile(song, tempDir)
        }
        assertFailsWith<IllegalArgumentException> {
            OpenNBS.decodeFromFile(tempDir)
        }
        Files.deleteIfExists(tempDir)
    }

    @Test
    fun `test decode tick index overflow throws IllegalArgumentException`() {
        val out = ByteArrayOutputStream()
        out.write(buildMinimalV6Header(layerCount = 0))
        val tickJumpEntry = byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0x00, 0x00)
        repeat(32769) { out.write(tickJumpEntry) }

        val exception = assertFailsWith<IllegalArgumentException> {
            OpenNBS.decodeFromByteArray(out.toByteArray())
        }
        assertEquals("Tick index overflowed", exception.message)
    }

    @Test
    fun `test decode layer index overflow throws IllegalArgumentException`() {
        val out = ByteArrayOutputStream()
        out.write(buildMinimalV6Header(layerCount = 0))
        out.write(byteArrayOf(0x01, 0x00)) // tick jump 1 -> tick 0
        val layerJumpNote = byteArrayOf(
            0xFF.toByte(), 0xFF.toByte(), // layer jump 65535
            0x00, 0x2D, 0x64, 0x64, 0x00, 0x00 // inst=0, key=45, vol=100, pan=100, pitch=0
        )
        repeat(32768) { out.write(layerJumpNote) }
        out.write(byteArrayOf(0xFF.toByte(), 0xFF.toByte())) // 32769th jump overflows layer negative

        val exception = assertFailsWith<IllegalArgumentException> {
            OpenNBS.decodeFromByteArray(out.toByteArray())
        }
        assertEquals("Layer index overflowed", exception.message)
    }

    @Test
    fun `test songs longer than 65535 ticks clamp header length and preserve notes`() {
        for (version in listOf(Version.CLASSIC, Version.V1, Version.V2, Version.V6)) {
            val song = Song(
                name = "Long Song $version",
                version = version,
                length = 0,
                layers = mapOf(
                    0 to Layer(
                        name = "Main",
                        notes = mapOf(
                            0 to Note(instrument = 0, key = 40),
                            40000 to Note(instrument = 1, key = 50),
                            70000 to Note(instrument = 2, key = 60)
                        )
                    )
                )
            )

            val decoded = OpenNBS.decodeFromByteArray(OpenNBS.encodeToByteArray(song))
            assertEquals(version, decoded.version)
            assertEquals(65535, decoded.length)
            assertEquals(Note(instrument = 0, key = 40), decoded.layers[0]?.notes?.get(0))
            assertEquals(Note(instrument = 1, key = 50), decoded.layers[0]?.notes?.get(40000))
            assertEquals(Note(instrument = 2, key = 60), decoded.layers[0]?.notes?.get(70000))
        }
    }

    @Test
    fun `test encode tick jump bounds`() {
        val jumpOverflow = Song(
            name = "Tick Jump Overflow",
            version = Version.V6,
            layers = mapOf(
                0 to Layer(name = "Main", notes = mapOf(65535 to Note(instrument = 0)))
            )
        )
        val exception = assertFailsWith<IllegalArgumentException> {
            OpenNBS.encodeToByteArray(jumpOverflow)
        }
        assertEquals("Tick jump out of range (1..65535): 65536", exception.message)

        val gapOverflow = Song(
            name = "Tick Gap Overflow",
            version = Version.V6,
            layers = mapOf(
                0 to Layer(
                    name = "Main",
                    notes = mapOf(
                        0 to Note(instrument = 0),
                        70000 to Note(instrument = 1)
                    )
                )
            )
        )
        val gapException = assertFailsWith<IllegalArgumentException> {
            OpenNBS.encodeToByteArray(gapOverflow)
        }
        assertEquals("Tick jump out of range (1..65535): 70000", gapException.message)

        val maxValidJump = Song(
            name = "Max Valid Jump",
            version = Version.V6,
            layers = mapOf(
                0 to Layer(
                    name = "Main",
                    notes = mapOf(
                        0 to Note(instrument = 0, key = 40),
                        65535 to Note(instrument = 1, key = 50)
                    )
                )
            )
        )
        val decoded = OpenNBS.decodeFromByteArray(OpenNBS.encodeToByteArray(maxValidJump))
        assertEquals(65535, decoded.length)
        assertEquals(Note(instrument = 0, key = 40), decoded.layers[0]?.notes?.get(0))
        assertEquals(Note(instrument = 1, key = 50), decoded.layers[0]?.notes?.get(65535))
    }

    @Test
    fun `test file operations propagate decode and encode errors`() {
        val tempFile = Files.createTempFile("opennbs_error", ".nbs")
        try {
            Files.write(tempFile, byteArrayOf(0x00, 0x00))
            assertFailsWith<EOFException> {
                OpenNBS.decodeFromFile(tempFile)
            }
            assertFailsWith<IllegalArgumentException> {
                OpenNBS.encodeToFile(Song(name = "Empty Classic", version = Version.CLASSIC, length = 0), tempFile)
            }
        } finally {
            Files.deleteIfExists(tempFile)
        }
    }

    @Test
    fun `test v5 song file`() {
        val song = decodeAndEncodeResource("song_v5.nbs")
        assertEquals(Version.V5, song.version)
        assertEquals("Nyan Cat", song.name)
    }

    @Test
    fun `test v4 song file`() {
        val song = decodeAndEncodeResource("song_v4.nbs")
        assertEquals(Version.V4, song.version)
        assertEquals("Nyan Cat", song.name)
    }

    @Test
    fun `test v3 song file`() {
        val song = decodeAndEncodeResource("song_v3.nbs")
        assertEquals(Version.V3, song.version)
        assertEquals("Nyan Cat", song.name)
    }

    @Test
    fun `test v2 song file`() {
        val song = decodeAndEncodeResource("song_v2.nbs")
        assertEquals(Version.V2, song.version)
        assertEquals("Nyan Cat", song.name)
    }

    @Test
    fun `test v1 song file`() {
        val song = decodeAndEncodeResource("song_v1.nbs")
        assertEquals(Version.V1, song.version)
        assertEquals("Nyan Cat", song.name)
    }

    @Test
    fun `test classic song file`() {
        val song = decodeAndEncodeResource("song_v0.nbs")
        assertEquals(Version.CLASSIC, song.version)
        assertEquals("Nyan Cat", song.name)
    }

    private fun encodeAndDecode(song: Song): Song {
        val outputStream = ByteArrayOutputStream()
        OpenNBS.encode(song, outputStream)
        val bytes = outputStream.toByteArray()

        val inputStream = ByteArrayInputStream(bytes)
        return OpenNBS.decode(inputStream)
    }

    private fun buildMinimalV6Header(layerCount: Int): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x00, 0x00, 0x06, 0x14)) // modern marker, V6, 20 vanilla instruments
        out.write(byteArrayOf(0x00, 0x00)) // length = 0
        out.write(layerCount and 0xFF)
        out.write((layerCount shr 8) and 0xFF)
        repeat(4) { out.write(byteArrayOf(0x00, 0x00, 0x00, 0x00)) } // name, author, originalAuthor, description
        out.write(byteArrayOf(0xE8.toByte(), 0x03)) // tempo = 1000
        out.write(byteArrayOf(0x00, 0x0A, 0x04)) // autoSaving, autoSavingDuration, timeSignature
        repeat(5) { out.write(byteArrayOf(0x00, 0x00, 0x00, 0x00)) } // stats ints
        out.write(byteArrayOf(0x00, 0x00, 0x00, 0x00)) // sourceFile
        out.write(byteArrayOf(0x00, 0x00, 0x00, 0x00)) // looping, maxLoopCount, loopStartTick
        return out.toByteArray()
    }

    private fun decodeAndEncodeResource(name: String): Song {
        val resource = this::class.java.classLoader.getResourceAsStream(name)
        assertNotNull(resource)

        val originalSong = OpenNBS.decode(resource)

        val outputStream = ByteArrayOutputStream()
        OpenNBS.encode(originalSong, outputStream)
        val bytes = outputStream.toByteArray()

        val inputStream = ByteArrayInputStream(bytes)
        val decodedSong = OpenNBS.decode(inputStream)

        assertEquals(originalSong, decodedSong)

        return decodedSong
    }
}
