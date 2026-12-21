package io.buszi.boomerang.internal.testutils

import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

// @RunWith is @Inherited, so test classes in other modules that extend this run with Robolectric too
@RunWith(RobolectricTestRunner::class)
actual abstract class PlatformTest actual constructor()
