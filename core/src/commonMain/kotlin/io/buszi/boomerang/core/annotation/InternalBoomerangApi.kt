package io.buszi.boomerang.core.annotation

import kotlin.RequiresOptIn.Level

/**
 * Marks declarations that are public only so that Boomerang's own modules can share them.
 *
 * They are not meant for apps: they may change or be removed in any release, without notice, and are not covered
 * by binary compatibility guarantees. Use the API of the integration modules (`compose`, `fragment`) instead.
 */
@RequiresOptIn(
    message = "This is an internal Boomerang API, shared between Boomerang's modules. Don't use it in your app.",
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
public annotation class InternalBoomerangApi
