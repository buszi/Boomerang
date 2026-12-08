package io.buszi.boomerang.compose

/**
 * Base class for every test in commonTest. On Android it runs the test with Robolectric, so the real
 * `Bundle`-backed implementations are tested; on the other platforms it does nothing.
 */
expect abstract class PlatformTest()
