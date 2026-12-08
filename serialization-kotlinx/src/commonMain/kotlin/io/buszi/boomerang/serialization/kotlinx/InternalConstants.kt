package io.buszi.boomerang.serialization.kotlinx

/** Key under which a top-level value that is not an object (collection, primitive, enum) is stored. */
internal const val ROOT_VALUE_KEY: String = "__root__"

/** Key under which each list or map element stores its value inside the element's own Boomerang. */
internal const val ELEMENT_VALUE_KEY: String = "v"
