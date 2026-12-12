package io.buszi.boomerang.compose

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import io.buszi.boomerang.core.Boomerang
import io.buszi.boomerang.core.BoomerangStore
import io.buszi.boomerang.core.DefaultBoomerangStore
import io.buszi.boomerang.core.annotation.ExperimentalBoomerangApi

@ExperimentalBoomerangApi
public class ObservableBoomerangStore(
    private val delegate: BoomerangStore = DefaultBoomerangStore(),
) : BoomerangStore by delegate {

    private var mutableVersion: Int by mutableIntStateOf(0)
    public val version: Int get() = mutableVersion

    override fun storeValue(key: String, value: Boomerang) {
        delegate.storeValue(key, value)
        mutableVersion++
    }

    override fun storeEvent(key: String) {
        delegate.storeEvent(key)
        mutableVersion++
    }

    override fun restoreState(boomerang: Boomerang) {
        delegate.restoreState(boomerang)
        mutableVersion++
    }
}
