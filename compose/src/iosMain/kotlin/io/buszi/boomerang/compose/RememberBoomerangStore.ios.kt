package io.buszi.boomerang.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.buszi.boomerang.core.BoomerangStore

/**
 * iOS-specific implementation of rememberBoomerangStore.
 * 
 * This implementation uses the standard remember function to keep the BoomerangStore instance
 * across recompositions. On iOS, the app process typically doesn't undergo configuration changes
 * like on Android, so we don't need the more complex state saving mechanism.
 *
 * @param T The type of BoomerangStore to remember
 * @param init A lambda that creates an initial instance of the BoomerangStore
 * @return The remembered BoomerangStore instance
 */
@Composable
public actual fun <T : BoomerangStore> rememberBoomerangStore(init: () -> T): T = remember(init)
