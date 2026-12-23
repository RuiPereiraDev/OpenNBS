# OpenNBS

[![Maven Central](https://img.shields.io/maven-central/v/dev.ruipereira.opennbs/opennbs)](https://central.sonatype.com/artifact/dev.ruipereira.opennbs/opennbs)
[![Test](https://github.com/RuiPereiraDev/OpenNBS/actions/workflows/test.yml/badge.svg)](https://github.com/RuiPereiraDev/OpenNBS/actions/workflows/test.yml)
[![API Docs](https://img.shields.io/badge/docs-Dokka-7F52FF)](https://opennbs.ruipereira.dev)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

A Kotlin library for reading and writing Note Block Song (`.nbs`) files across all format versions (Classic through Version 6).

## Features

- Supports all NBS format versions from Classic (`Version.CLASSIC`) through Version 6 (`Version.V6`), including encoding to older format versions.
- Immutable, wire-validated data models (`Song`, `Layer`, `Note`, `Instrument`, `Version`) with unmodifiable decoded collections.
- Multiple I/O targets: files (`Path`), raw `ByteArray`, and `InputStream`/`OutputStream`.
- Experimental OpenNBS Tempo Changer support via `@TempoChangeAPI`.
- Java 8+ bytecode (`jvmToolchain(8)`) with `@JvmStatic` and `@JvmOverloads` for clean Java interoperability.
- Zero extra runtime dependencies beyond the Kotlin standard library.

## Installation

OpenNBS is published on Maven Central.

### Gradle (Kotlin DSL)

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    implementation("dev.ruipereira.opennbs:opennbs:VERSION")
}
```

### Apache Maven

```xml
<dependencies>
    <dependency>
        <groupId>dev.ruipereira.opennbs</groupId>
        <artifactId>opennbs</artifactId>
        <version>VERSION</version>
    </dependency>
</dependencies>
```

## Usage

### Decoding and encoding files

```kotlin
import dev.ruipereira.opennbs.OpenNBS
import dev.ruipereira.opennbs.Version
import kotlin.io.path.Path

val song = OpenNBS.decodeFromFile(Path("song.nbs"))
println("Song: ${song.name} by ${song.author}")

// Encode using the song's version
OpenNBS.encodeToFile(song, Path("output.nbs"))

// Or encode to a specific target NBS version
OpenNBS.encodeToFile(song, Path("output-v5.nbs"), Version.V5)
```

### Byte arrays and streams

```kotlin
import dev.ruipereira.opennbs.OpenNBS
import java.io.ByteArrayOutputStream

val bytes: ByteArray = OpenNBS.encodeToByteArray(song)
val decodedFromBytes = OpenNBS.decodeFromByteArray(bytes)

// Callers remain responsible for closing streams
val outputStream = ByteArrayOutputStream()
outputStream.use { OpenNBS.encode(decodedFromBytes, it) }

val decodedFromStream = outputStream.toByteArray().inputStream().use {
    OpenNBS.decode(it)
}
```

### Experimental Tempo Changers

Tempo Changer support is opt-in via `@TempoChangeAPI`. Tempo values are expressed in hundredths of a tick per second (`TPS * 100`, e.g., `1000` is 10.00 TPS).

```kotlin
import dev.ruipereira.opennbs.OpenNBS
import dev.ruipereira.opennbs.TempoChangeAPI
import kotlin.io.path.Path

@OptIn(TempoChangeAPI::class)
fun inspectTempoChanges() {
    val song = OpenNBS.decodeFromFile(Path("tempo.nbs"))
    if (song.hasTempoChanger) {
        println("Tempo changes: ${song.tempoChanges}")
        println("Tempo at tick 100: ${song.getTempoAtTick(100)}")
    }
}
```

### Java

```java
import dev.ruipereira.opennbs.OpenNBS;
import dev.ruipereira.opennbs.Song;
import dev.ruipereira.opennbs.Version;
import java.nio.file.Path;
import java.nio.file.Paths;

Path inputPath = Paths.get("song.nbs");
Song song = OpenNBS.decodeFromFile(inputPath);
System.out.println("Song: " + song.getName() + " by " + song.getAuthor());

// Encode using the song's version
OpenNBS.encodeToFile(song, Paths.get("output.nbs"));

// Or encode to a specific target NBS version
OpenNBS.encodeToFile(song, Paths.get("output-v5.nbs"), Version.V5);
```

## Documentation

- API reference (Dokka): [opennbs.ruipereira.dev](https://opennbs.ruipereira.dev)
- Release notes / changelog: [GitHub Releases](https://github.com/RuiPereiraDev/OpenNBS/releases)

## License

OpenNBS is licensed under the [MIT License](LICENSE).
