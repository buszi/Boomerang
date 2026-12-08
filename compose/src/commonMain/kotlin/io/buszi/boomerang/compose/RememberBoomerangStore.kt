package io.buszi.boomerang.compose

import androidx.compose.runtime.Composable
import io.buszi.boomerang.core.BoomerangStore

/**
 * Remembers a BoomerangStore across recompositions, and saves and restores it like other saveable state.
 *
 * It uses rememberSaveable on every platform, so the store's entries survive the composable leaving the composition
 * while its saved state is kept (for example a navigation destination on the back stack). On Android they also
 * survive configuration changes and process death, saved in a Bundle.
 *
 * @param T The type of BoomerangStore to remember
 * @param init A lambda that creates an initial instance of the BoomerangStore
 * @return The remembered BoomerangStore instance
 */
@Composable
public expect fun <T : BoomerangStore> rememberBoomerangStore(init: () -> T): T
