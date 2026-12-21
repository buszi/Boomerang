package io.buszi.boomerang

import android.content.Context
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.Fragment

/**
 * Builds the simple screens of the Fragment demo in code: a scrollable column of texts and buttons. The demo is about
 * passing results, so the views are kept as plain as possible.
 */
internal class ScreenBuilder(private val context: Context) {

    val column = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val padding = (16 * context.resources.displayMetrics.density).toInt()
        setPadding(padding, padding, padding, padding)
    }

    fun title(text: String) {
        column.addView(TextView(context).apply {
            this.text = text
            textSize = 24f
        })
    }

    /** A text the Fragment updates; keep the returned view until `onDestroyView`. */
    fun label(): TextView = TextView(context).also(column::addView)

    fun button(text: String, onClick: () -> Unit): Button = Button(context).also { button ->
        button.text = text
        button.isAllCaps = false
        button.setOnClickListener { onClick() }
        column.addView(button)
    }
}

/** A scrollable screen built by [build]. */
internal fun Fragment.screen(build: ScreenBuilder.() -> Unit): View =
    ScrollView(requireContext()).apply {
        addView(ScreenBuilder(requireContext()).apply(build).column)
    }
