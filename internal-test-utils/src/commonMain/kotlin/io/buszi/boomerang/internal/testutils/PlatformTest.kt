package io.buszi.boomerang.internal.testutils

/**
 * Base class for every test in a `commonTest` source set. On Android it runs the test with Robolectric, so the real
 * `Bundle`-backed implementations are tested; on the other platforms it does nothing. A test class that doesn't
 * extend it fails on Android with "Method ... not mocked" or `initializationError`.
 */
expect abstract class PlatformTest()
