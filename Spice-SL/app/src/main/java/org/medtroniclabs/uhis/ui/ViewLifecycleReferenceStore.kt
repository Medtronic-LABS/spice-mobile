package org.medtroniclabs.uhis.ui

import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

internal class ViewLifecycleReferenceStore {
    private val delegates = mutableListOf<ClearOnDestroyView<*>>()

    fun <T : Any> create(): ReadWriteProperty<Any?, T> = ClearOnDestroyView<T>().also(delegates::add)

    fun clear() {
        delegates.forEach(ClearOnDestroyView<*>::clear)
    }
}

/** Holds a Fragment view-scoped reference only until its view lifecycle is destroyed. */
internal class ClearOnDestroyView<T : Any> : ReadWriteProperty<Any?, T> {
    private var value: T? = null

    override fun getValue(
        thisRef: Any?,
        property: KProperty<*>,
    ): T = checkNotNull(value) { "${property.name} is only available between onCreateView and onDestroyView" }

    override fun setValue(
        thisRef: Any?,
        property: KProperty<*>,
        value: T,
    ) {
        this.value = value
    }

    fun clear() {
        value = null
    }
}
