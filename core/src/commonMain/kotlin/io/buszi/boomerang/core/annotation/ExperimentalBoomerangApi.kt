package io.buszi.boomerang.core.annotation

import kotlin.RequiresOptIn.Level

/**
 * Marks Boomerang APIs that are experimental.
 *
 * An experimental API may change its behavior or signature, or be removed, in any release, including minor ones,
 * and is not covered by binary compatibility guarantees. Opt in with `@OptIn(ExperimentalBoomerangApi::class)`
 * or the `-opt-in=io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi` compiler option.
 */
@RequiresOptIn(
    message = "This Boomerang API is experimental and may change or be removed in a future release.",
    level = Level.ERROR,
)
@MustBeDocumented
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.TYPEALIAS,
)
public annotation class ExperimentalBoomerangApi
