package io.buszi.boomerang.internal.testutils

import android.os.Bundle
import androidx.fragment.app.Fragment

/**
 * A Fragment that runs [onCreateBlock] in `onCreate`, where catchers have to be registered. Set the block before
 * adding the Fragment. Not restorable after recreation, because the block isn't saved.
 */
class CatchingFragment : Fragment() {
    var onCreateBlock: Fragment.() -> Unit = {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onCreateBlock()
    }
}
