package org.medtroniclabs.uhis.repo

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.medtroniclabs.uhis.common.SecuredPreference
import java.util.concurrent.atomic.AtomicBoolean

enum class ConfigRefreshResult { NO_VERSION, UNCHANGED, REFRESHED, REPULL_FAILED, CHECK_FAILED }

/** Persists the last fully applied server config version; absent until the server sends one. */
object ConfigVersionStore {
    private val key = SecuredPreference.EnvironmentKey.APPLIED_CONFIG_VERSION.name

    fun get(): Long? = if (SecuredPreference.contains(key)) SecuredPreference.getLong(key) else null

    fun put(version: Long) = SecuredPreference.putLong(key, version)
}

/**
 * Lets one process report the already-applied config version once.
 *
 * Home and the scheduled sync both check the version at launch. The first unchanged check reports it.
 * Later checks in the same process do not.
 */
object AppliedConfigVersionReporter {
    private val inUseReported = AtomicBoolean(false)

    /**
     * @return true only for the first caller in this process
     */
    fun claimInUseReport(): Boolean = inUseReported.compareAndSet(false, true)

    fun reset() {
        inUseReported.set(false)
    }
}

/**
 * Plain-Kotlin decision logic (JVM-testable): all I/O is injected.
 *
 * [fetchServerVersion] only decides whether to pull. The version that counts as applied is the
 * `configVersion` on the body [repull] commits, and [repull] stores that itself. This object must not
 * write the check-endpoint number: a check that has moved ahead of the body would then mark the new
 * version applied while Room still holds the older body, and the next check would skip the pull.
 */
object ConfigVersionRefresher {
    /**
     * Single-flight: the foreground check and the sync worker both start at launch. Without this each sees
     * "changed" before the other has stored the new version and both re-pull. A second caller now waits,
     * then reads the version [repull] stored. It gets UNCHANGED when that version equals the check.
     * When the committed body is still older, the waiter pulls again.
     */
    private val lock = Mutex()

    suspend fun refresh(
        fetchServerVersion: suspend () -> Long?,
        appliedVersion: () -> Long?,
        repull: suspend () -> Boolean,
    ): ConfigRefreshResult = lock.withLock { refreshLocked(fetchServerVersion, appliedVersion, repull) }

    private suspend fun refreshLocked(
        fetchServerVersion: suspend () -> Long?,
        appliedVersion: () -> Long?,
        repull: suspend () -> Boolean,
    ): ConfigRefreshResult {
        val server = try {
            fetchServerVersion()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return ConfigRefreshResult.CHECK_FAILED // offline / error: keep last applied config
        } ?: return ConfigRefreshResult.NO_VERSION
        if (server == appliedVersion()) return ConfigRefreshResult.UNCHANGED
        val ok = try {
            repull()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        if (!ok) return ConfigRefreshResult.REPULL_FAILED
        return ConfigRefreshResult.REFRESHED
    }
}
