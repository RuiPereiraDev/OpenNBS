package dev.ruipereira.opennbs

/**
 * Represents an NBS format version supported by OpenNBS.
 *
 * @property asInt The numeric identifier stored in the `.nbs` header (`0` for [CLASSIC], `1..6` for versioned formats).
 */
public enum class Version(
    public val asInt: Int
) {
    /**
     * Original unversioned NBS format with 16 built-in instruments and no layer panning, looping, or note extensions.
     */
    CLASSIC(0),

    /** NBS format version 1, introducing the versioned header and configurable vanilla instrument count. */
    V1(1),

    /** NBS format version 2, adding stereo panning support for layers. */
    V2(2),

    /** NBS format version 3, restoring the explicit song length field in the header. */
    V3(3),

    /** NBS format version 4, adding loop settings, layer locking, and per-note volume, panning, and pitch. */
    V4(4),

    /** NBS format version 5, expanding custom instrument limits and allowing subfolder sound file paths. */
    V5(5),

    /** NBS format version 6, updating the default vanilla instrument count from `16` to `20`. */
    V6(6);

    /** Factory functions for [Version]. */
    public companion object {
        private val map = entries.associateBy(Version::asInt)

        /**
         * Returns the [Version] corresponding to [value], or `null` if [value] does not match any supported version.
         *
         * @param value The numeric NBS format version identifier.
         * @return The matching [Version], or `null` if unsupported.
         */
        @JvmStatic
        public fun fromInt(value: Int): Version? = map[value]
    }
}
