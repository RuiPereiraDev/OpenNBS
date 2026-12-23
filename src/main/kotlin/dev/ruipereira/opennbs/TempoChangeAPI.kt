package dev.ruipereira.opennbs

/**
 * Marks declarations belonging to the experimental Tempo Change API.
 *
 * Tempo changers are an OpenNBS convention that uses a custom [Instrument] named
 * [Instrument.TEMPO_CHANGER_INSTRUMENT_NAME] whose note [pitch][Note.pitch] encodes a new song tempo. This API is
 * subject to change or removal in future versions without notice.
 *
 * @see Song.tempoChanges
 * @see Song.hasTempoChanger
 * @see Song.getTempoAtTick
 * @see Note.tempoFromPitch
 * @see Instrument.isTempoChanger
 */
@RequiresOptIn(
    level = RequiresOptIn.Level.ERROR,
    message = "This API is experimental. It could change in the future without notice."
)
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.FIELD,
)
@MustBeDocumented
public annotation class TempoChangeAPI
