package org.medtroniclabs.uhis.appextensions

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Collects this flow while [owner] is at least in [minActiveState], by default started, the way
 * `LiveData.observe` does. Pass `viewLifecycleOwner` from a fragment, and call it once per flow:
 * it does not block the caller.
 *
 * Unlike LiveData, collection restarts each time [owner] gets back to [minActiveState], so a
 * StateFlow delivers its current value again and [action] must be safe to repeat.
 */
fun <T> Flow<T>.collectOnLifecycle(
    owner: LifecycleOwner,
    minActiveState: Lifecycle.State = Lifecycle.State.STARTED,
    action: suspend (T) -> Unit,
): Job =
    owner.lifecycleScope.launch {
        owner.repeatOnLifecycle(minActiveState) {
            collect { action(it) }
        }
    }
