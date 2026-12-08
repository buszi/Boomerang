package io.buszi.boomerang.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import io.buszi.boomerang.core.BoomerangStore

/**
 * Desktop implementation of rememberBoomerangStore.
 *
 * Uses rememberSaveable, like Android, so the store survives its composable leaving the composition while its
 * saved state is kept, for example a navigation destination on the back stack. The state stays in memory; there is
 * no process death to survive.
 *
 * @param T The type of BoomerangStore to remember
 * @param init A lambda that creates an initial instance of the BoomerangStore
 * @return The remembered BoomerangStore instance
 */
@Composable
public actual fun <T : BoomerangStore> rememberBoomerangStore(init: () -> T): T =
    rememberSaveable(
        saver = Saver(
            save = { it.packState() },
            restore = { init().apply { restoreState(it) } },
        ),
        init = init,
    )
