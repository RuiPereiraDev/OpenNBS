package dev.ruipereira.opennbs

/**
 * Marks declarations that are experimental and related to Tempo Changes.
 *
 * This API is subject to change in future versions.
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
