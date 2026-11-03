package org.medtroniclabs.uhis

/**
 * Values keyed by a host that must not outlive that host.
 *
 * Each key is a strong reference. [get] drops the key by default so a destroyed
 * host does not stay reachable from the application.
 */
internal class ActivityFragmentCallbackRegistry<K, V> {
    private val callbacks = LinkedHashMap<K, V>()

    fun add(
        key: K,
        value: V,
    ) {
        callbacks[key] = value
    }

    /**
     * Returns the value stored for [key].
     *
     * [remove] defaults to true, which deletes the entry and then returns the value.
     * Pass false to return the value and leave the entry in place.
     */
    fun get(
        key: K,
        remove: Boolean = true,
    ): V? =
        if (remove) {
            callbacks.remove(key)
        } else {
            callbacks[key]
        }
}
