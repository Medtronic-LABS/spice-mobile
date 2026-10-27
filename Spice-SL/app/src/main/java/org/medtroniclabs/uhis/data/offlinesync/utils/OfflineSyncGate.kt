package org.medtroniclabs.uhis.data.offlinesync.utils

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration

/**
 * Serialises `ScheduledSyncWork` against `GetSyncStatusWorker` so the two never run at the
 * same time.
 *
 * Both workers execute in the app's single process, so an in-memory lock is a real guarantee
 * here rather than the best-effort snapshot a WorkManager state query would give.
 *
 * This is deliberately a different lock from the posting mutex inside OfflineSyncRepository.
 * The order is always this gate first, then that mutex: ScheduledSyncWork holds the gate and
 * then calls postOfflineUnSyncedChangesWithMutex(), while GetSyncStatusWorker never posts at
 * all. Acquiring the two in the opposite order anywhere would deadlock.
 */
@Singleton
class OfflineSyncGate @Inject constructor() {
    private val mutex = Mutex()

    /**
     * Runs [block] only when the gate is free, returning null immediately - without
     * waiting - when the other worker holds it.
     */
    suspend fun <T> tryRun(block: suspend () -> T): T? {
        if (!mutex.tryLock()) {
            return null
        }
        return try {
            block()
        } finally {
            mutex.unlock()
        }
    }

    /**
     * Waits up to [timeout] for the gate and then runs [block], returning null if the gate
     * never became free in time.
     */
    suspend fun <T> runWhenFree(
        timeout: Duration,
        block: suspend () -> T,
    ): T? =
        withTimeoutOrNull(timeout) {
            mutex.withLock { block() }
        }
}
