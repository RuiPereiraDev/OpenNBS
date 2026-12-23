# OpenNBS

A Kotlin library for reading and writing Note Block Song (.nbs) files.

### Adding OpenNBS to your project

OpenNBS is published on Maven Central.

#### Gradle (Kotlin DSL)
```kotlin
repositories {
    mavenCentral()
}

dependencies {
    implementation("dev.ruipereira.opennbs:opennbs:VERSION")
}
```

#### Apache Maven
```xml
<dependencies>
    <dependency>
        <groupId>dev.ruipereira.opennbs</groupId>
        <artifactId>opennbs</artifactId>
        <version>VERSION</version>
    </dependency>
</dependencies>
```

### Usage

#### Decoding a file
```kotlin
import dev.ruipereira.opennbs.OpenNBS
import kotlin.io.path.Path

val path = Path("song.nbs")
val song = OpenNBS.decodeFromFile(path)

println("Song: ${song.name} by ${song.author}")
```

#### Encoding a file
```kotlin
import dev.ruipereira.opennbs.OpenNBS
import kotlin.io.path.Path

val outputPath = Path("output.nbs")
OpenNBS.encodeToFile(song, outputPath)
```
