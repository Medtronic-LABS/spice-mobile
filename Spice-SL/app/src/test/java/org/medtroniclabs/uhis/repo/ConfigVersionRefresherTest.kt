package org.medtroniclabs.uhis.repo

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConfigVersionRefresherTest {
    private var stored: Long? = null
    private var repulls = 0

    /**
     * [bodyVersion] is what the committed metadata body carries. The re-pull stores that number, the same way
     * [org.medtroniclabs.uhis.repo.MetaRepository.getMetaDataInformation] stores `meta.configVersion`. Null means
     * the body omitted it, so nothing is stored.
     */
    private fun run(
        server: suspend () -> Long?,
        repullOk: Boolean = true,
        repullThrows: Boolean = false,
        bodyVersion: Long? = null,
    ) = runBlocking {
        ConfigVersionRefresher.refresh(
            fetchServerVersion = server,
            appliedVersion = { stored },
            repull = {
                repulls++
                if (repullThrows) error("boom")
                if (repullOk) bodyVersion?.let { stored = it }
                repullOk
            },
        )
    }

    @Test
    fun noServerVersion_noRepull_nothingStored() {
        assertEquals(ConfigRefreshResult.NO_VERSION, run({ null }))
        assertEquals(0, repulls)
        assertNull(stored)
    }

    @Test
    fun sameVersion_noRepull() {
        stored = 5
        assertEquals(ConfigRefreshResult.UNCHANGED, run({ 5L }))
        assertEquals(0, repulls)
        assertEquals(5L, stored)
    }

    @Test
    fun differentVersion_repulls_andKeepsTheBodyVersion() {
        stored = 4
        // The check has moved to 5. The body that was committed is still 4, so 4 stays stored.
        assertEquals(ConfigRefreshResult.REFRESHED, run({ 5L }, bodyVersion = 4L))
        assertEquals(1, repulls)
        assertEquals(4L, stored)
        // The next check still sees 5 against 4, so it pulls again. Once the body is 5, the check stops.
        assertEquals(ConfigRefreshResult.REFRESHED, run({ 5L }, bodyVersion = 5L))
        assertEquals(5L, stored)
        assertEquals(ConfigRefreshResult.UNCHANGED, run({ 5L }))
        assertEquals(2, repulls)
    }

    @Test
    fun bodyWithoutVersion_doesNotStampTheCheckVersion() {
        stored = 4
        assertEquals(ConfigRefreshResult.REFRESHED, run({ 5L }, bodyVersion = null))
        assertEquals(4L, stored)
        assertEquals(ConfigRefreshResult.REFRESHED, run({ 5L }, bodyVersion = null))
        assertEquals(2, repulls)
    }

    @Test
    fun firstVersionEver_repullStoresTheBodyVersion() {
        assertEquals(ConfigRefreshResult.REFRESHED, run({ 1L }, bodyVersion = 1L))
        assertEquals(1L, stored)
    }

    @Test
    fun repullFailure_versionNotUpdated() {
        stored = 5
        assertEquals(ConfigRefreshResult.REPULL_FAILED, run({ 6L }, repullOk = false))
        assertEquals(5L, stored)
        assertEquals(ConfigRefreshResult.REPULL_FAILED, run({ 6L }, repullThrows = true))
        assertEquals(5L, stored)
    }

    @Test
    fun checkFailure_swallowed_lastConfigKept() {
        stored = 5
        assertEquals(ConfigRefreshResult.CHECK_FAILED, run({ throw java.io.IOException("offline") }))
        assertEquals(0, repulls)
        assertEquals(5L, stored)
    }

    @Test
    fun concurrentCallers_repullOnce_secondSeesUnchanged() {
        stored = 5
        val results = runBlocking {
            List(3) {
                async {
                    ConfigVersionRefresher.refresh(
                        fetchServerVersion = { 6L },
                        appliedVersion = { stored },
                        repull = {
                            delay(50) // a real re-pull suspends on the network; the others must not start meanwhile
                            repulls++
                            stored = 6L // the committed body carried the same version the check returned
                            true
                        },
                    )
                }
            }.awaitAll()
        }
        assertEquals(1, repulls)
        assertEquals(1, results.count { it == ConfigRefreshResult.REFRESHED })
        assertEquals(2, results.count { it == ConfigRefreshResult.UNCHANGED })
        assertEquals(6L, stored)
    }
}
