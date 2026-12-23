# Module OpenNBS

OpenNBS is a Kotlin library for decoding and encoding Note Block Song (`.nbs`) files across all
format versions, from [Classic][dev.ruipereira.opennbs.Version.CLASSIC] through
[Version 6][dev.ruipereira.opennbs.Version.V6].

## Quick Start

```kotlin
import dev.ruipereira.opennbs.OpenNBS
import kotlin.io.path.Path

val song = OpenNBS.decodeFromFile(Path("song.nbs"))
OpenNBS.encodeToFile(song, Path("output.nbs"))
```

# Package dev.ruipereira.opennbs

Core data models ([Song][dev.ruipereira.opennbs.Song], [Layer][dev.ruipereira.opennbs.Layer],
[Note][dev.ruipereira.opennbs.Note], [Instrument][dev.ruipereira.opennbs.Instrument],
[Version][dev.ruipereira.opennbs.Version]) and codec utilities
([OpenNBS][dev.ruipereira.opennbs.OpenNBS]) for reading and writing Note Block Song (`.nbs`) files.
