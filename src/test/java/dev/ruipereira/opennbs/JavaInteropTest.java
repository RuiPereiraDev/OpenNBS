package dev.ruipereira.opennbs;

import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class JavaInteropTest {
    @Test
    public void testVersionFromInt() {
        assertEquals(Version.CLASSIC, Version.fromInt(0));
        assertEquals(Version.V1, Version.fromInt(1));
        assertEquals(Version.V2, Version.fromInt(2));
        assertEquals(Version.V3, Version.fromInt(3));
        assertEquals(Version.V4, Version.fromInt(4));
        assertEquals(Version.V5, Version.fromInt(5));
        assertEquals(Version.V6, Version.fromInt(6));
        assertNull(Version.fromInt(-1));
        assertNull(Version.fromInt(7));
    }

    @Test
    public void testOpenNBSStreamAndByteArrayOverloads() throws IOException {
        Song song = loadSongV5();

        byte[] defaultBytes = OpenNBS.encodeToByteArray(song);
        assertEquals(song, OpenNBS.decodeFromByteArray(defaultBytes));

        byte[] v4Bytes = OpenNBS.encodeToByteArray(song, Version.V4);
        assertEquals(Version.V4, OpenNBS.decodeFromByteArray(v4Bytes).getVersion());

        ByteArrayOutputStream defaultOut = new ByteArrayOutputStream();
        OpenNBS.encode(song, defaultOut);
        assertEquals(song, OpenNBS.decodeFromByteArray(defaultOut.toByteArray()));

        ByteArrayOutputStream v3Out = new ByteArrayOutputStream();
        OpenNBS.encode(song, v3Out, Version.V3);
        assertEquals(Version.V3, OpenNBS.decodeFromByteArray(v3Out.toByteArray()).getVersion());
    }

    @Test
    public void testOpenNBSFileOverloads() throws IOException {
        Song song = loadSongV5();
        Path tempFile = Files.createTempFile("opennbs_java_interop", ".nbs");
        try {
            OpenNBS.encodeToFile(song, tempFile);
            assertEquals(song, OpenNBS.decodeFromFile(tempFile));

            OpenNBS.encodeToFile(song, tempFile, Version.V4);
            assertEquals(Version.V4, OpenNBS.decodeFromFile(tempFile).getVersion());
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

    private Song loadSongV5() throws IOException {
        InputStream stream = JavaInteropTest.class.getClassLoader().getResourceAsStream("song_v5.nbs");
        assertNotNull(stream);
        try {
            return OpenNBS.decode(stream);
        } finally {
            stream.close();
        }
    }
}
