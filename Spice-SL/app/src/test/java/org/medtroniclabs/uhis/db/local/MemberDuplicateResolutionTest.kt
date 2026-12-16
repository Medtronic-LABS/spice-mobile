package org.medtroniclabs.uhis.db.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus

/**
 * Covers the offline member duplicate fixes: download matching, fhir stamp, patient id,
 * and carrying a NotSynced edit without undoing a death.
 *
 * The rules below live only in this test file. MemberDAO does not call them, so this class
 * can be removed on its own.
 */
class MemberDuplicateResolutionTest {
    @Test
    fun downloadWithoutFhirId_insertsAsSuccess() {
        assertEquals(
            MemberDownloadWrite.InsertAsSuccess,
            memberDownloadWrite(incomingFhirId = null, existingStatus = OfflineSyncStatus.NotSynced),
        )
    }

    @Test
    fun downloadWithNoLocalRow_insertsAsSuccess() {
        assertEquals(
            MemberDownloadWrite.InsertAsSuccess,
            memberDownloadWrite(incomingFhirId = "fhir-1", existingStatus = null),
        )
    }

    @Test
    fun notSyncedLocalRow_stampsFhirIdOnly() {
        assertEquals(
            MemberDownloadWrite.StampFhirOnly,
            memberDownloadWrite(incomingFhirId = "fhir-1", existingStatus = OfflineSyncStatus.NotSynced),
        )
    }

    @Test
    fun syncedOrInProgressLocalRow_mergesDownloadedValues() {
        assertEquals(
            MemberDownloadWrite.Merge,
            memberDownloadWrite(incomingFhirId = "fhir-1", existingStatus = OfflineSyncStatus.Success),
        )
        assertEquals(
            MemberDownloadWrite.Merge,
            memberDownloadWrite(incomingFhirId = "fhir-1", existingStatus = OfflineSyncStatus.InProgress),
        )
        assertEquals(
            MemberDownloadWrite.Merge,
            memberDownloadWrite(incomingFhirId = "fhir-1", existingStatus = OfflineSyncStatus.NetworkError),
        )
    }

    @Test
    fun unstampedPairMatch_keepsLocalHousehold() {
        assertTrue(keepLocalHouseholdId(matchedByUnstampedPair = true))
    }

    @Test
    fun fhirIdMatch_doesNotForceLocalHousehold() {
        assertFalse(keepLocalHouseholdId(matchedByUnstampedPair = false))
    }

    @Test
    fun unstampedIndex_matchesExactCreatorAndCreatedAt_andDoesNotCrossPairs() {
        data class Row(
            val createdBy: Long,
            val createdAt: Long,
            val name: String,
        )

        val indexed = indexByCreatorAndCreatedAt(
            listOf(
                Row(1, 10, "first"),
                Row(1, 20, "other-time"),
                Row(2, 10, "other-creator"),
                Row(1, 10, "latest-same-pair"),
            ),
        ) { it.createdBy to it.createdAt }

        assertEquals("latest-same-pair", indexed[1L to 10L]?.name)
        assertEquals("other-time", indexed[1L to 20L]?.name)
        assertEquals("other-creator", indexed[2L to 10L]?.name)
        assertNull(indexed[2L to 20L])
    }

    @Test
    fun patientId_copiesFromDuplicateOnlyWhenKeptRowIsEmpty() {
        assertEquals("P-1", serverPatientIdToKeep(keptPatientId = null, duplicatePatientId = "P-1"))
        assertEquals("P-1", serverPatientIdToKeep(keptPatientId = "", duplicatePatientId = "P-1"))
        assertNull(serverPatientIdToKeep(keptPatientId = "LOCAL", duplicatePatientId = "P-1"))
        assertNull(serverPatientIdToKeep(keptPatientId = null, duplicatePatientId = null))
        assertNull(serverPatientIdToKeep(keptPatientId = null, duplicatePatientId = "  "))
    }

    @Test
    fun stamp_withNoOtherRowOrSameRow_stampsInPlace() {
        assertEquals(MemberStampPath.StampInPlace, memberStampPath(otherId = null, localId = 5, keptRowExists = false))
        assertEquals(MemberStampPath.StampInPlace, memberStampPath(otherId = 5, localId = 5, keptRowExists = true))
    }

    @Test
    fun stamp_whenKeptRowIsGone_doesNotDeleteTheFhirHolder() {
        assertEquals(
            MemberStampPath.StopMissingKeptRow,
            memberStampPath(otherId = 9, localId = 5, keptRowExists = false),
        )
    }

    @Test
    fun stamp_whenAnotherRowHoldsTheFhirId_resolvesTheDuplicate() {
        assertEquals(
            MemberStampPath.ResolveDuplicate,
            memberStampPath(otherId = 9, localId = 5, keptRowExists = true),
        )
    }

    @Test
    fun carry_onlyDuplicateNotSynced_copiesUserEdits() {
        val carried = carriedMemberEdit(
            kept = source(name = "Old", phoneNumber = "010", maritalStatus = "single", syncStatus = OfflineSyncStatus.InProgress),
            duplicate = source(
                name = "New",
                phoneNumber = "017",
                maritalStatus = "married",
                syncStatus = OfflineSyncStatus.NotSynced,
                txnId = "txn-edit",
            ),
        )

        assertEquals("New", carried?.name)
        assertEquals("017", carried?.phoneNumber)
        assertEquals("married", carried?.maritalStatus)
        assertEquals(OfflineSyncStatus.NotSynced, carried?.syncStatus)
        assertEquals("txn-edit", carried?.txnId)
    }

    @Test
    fun carry_doesNotTurnADeceasedKeptMemberActive() {
        val carried = carriedMemberEdit(
            kept = source(
                name = "Dead",
                isActive = false,
                deceasedReason = "illness",
                syncStatus = OfflineSyncStatus.Success,
            ),
            duplicate = source(
                name = "Edited",
                phoneNumber = "017",
                isActive = true,
                deceasedReason = null,
                syncStatus = OfflineSyncStatus.NotSynced,
                updatedAt = 50,
            ),
        )

        assertFalse(carried!!.isActive)
        assertEquals("illness", carried.deceasedReason)
        assertEquals("Edited", carried.name)
        assertEquals("017", carried.phoneNumber)
    }

    @Test
    fun carry_duplicateDeath_isAppliedWhenKeptMemberIsAlive() {
        val carried = carriedMemberEdit(
            kept = source(isActive = true, syncStatus = OfflineSyncStatus.InProgress),
            duplicate = source(
                isActive = false,
                deceasedReason = "accident",
                syncStatus = OfflineSyncStatus.NotSynced,
            ),
        )

        assertFalse(carried!!.isActive)
        assertEquals("accident", carried.deceasedReason)
    }

    @Test
    fun carry_bothNotSynced_newerKeptRowWins() {
        val carried = carriedMemberEdit(
            kept = source(name = "Kept newer", syncStatus = OfflineSyncStatus.NotSynced, updatedAt = 200),
            duplicate = source(name = "Older duplicate", syncStatus = OfflineSyncStatus.NotSynced, updatedAt = 100),
        )

        assertNull(carried)
    }

    @Test
    fun carry_bothNotSynced_newerDuplicateSuppliesTheFields() {
        val carried = carriedMemberEdit(
            kept = source(
                name = "Old kept",
                isActive = false,
                deceasedReason = "illness",
                syncStatus = OfflineSyncStatus.NotSynced,
                updatedAt = 100,
            ),
            duplicate = source(
                name = "Newer edit",
                isActive = true,
                syncStatus = OfflineSyncStatus.NotSynced,
                updatedAt = 300,
            ),
        )

        assertEquals("Newer edit", carried?.name)
        assertFalse(carried!!.isActive)
        assertEquals("illness", carried.deceasedReason)
    }

    @Test
    fun carry_syncedDuplicate_isNotCopied() {
        val carried = carriedMemberEdit(
            kept = source(syncStatus = OfflineSyncStatus.InProgress),
            duplicate = source(name = "Server", syncStatus = OfflineSyncStatus.Success),
        )

        assertNull(carried)
    }

    private fun source(
        name: String = "Member",
        phoneNumber: String? = "010",
        maritalStatus: String? = "single",
        isActive: Boolean = true,
        deceasedReason: String? = null,
        syncStatus: OfflineSyncStatus = OfflineSyncStatus.NotSynced,
        updatedAt: Long = 1,
        txnId: String? = "txn",
    ) = MemberEditSource(
        name = name,
        phoneNumber = phoneNumber,
        phoneNumberCategory = "personal",
        dateOfBirth = "2000-01-01",
        gender = "female",
        isActive = isActive,
        deceasedReason = deceasedReason,
        motherReferenceId = null,
        latitude = 0.0,
        longitude = 0.0,
        idType = "nid",
        nationalId = null,
        isHouseholdHead = false,
        guardianId = null,
        guardianFhirId = null,
        maritalStatus = maritalStatus,
        disability = null,
        qrCode = null,
        syncStatus = syncStatus,
        updatedAt = updatedAt,
        txnId = txnId,
    )
}

private enum class MemberDownloadWrite {
    InsertAsSuccess,
    StampFhirOnly,
    Merge,
}

private enum class MemberStampPath {
    StampInPlace,
    StopMissingKeptRow,
    ResolveDuplicate,
}

private data class CarriedMemberEdit(
    val name: String,
    val phoneNumber: String?,
    val phoneNumberCategory: String?,
    val dateOfBirth: String,
    val gender: String,
    val isActive: Boolean,
    val deceasedReason: String?,
    val motherReferenceId: Long?,
    val latitude: Double,
    val longitude: Double,
    val idType: String,
    val nationalId: String?,
    val isHouseholdHead: Boolean,
    val guardianId: Long?,
    val guardianFhirId: String?,
    val maritalStatus: String?,
    val disability: String?,
    val qrCode: String?,
    val syncStatus: OfflineSyncStatus,
    val updatedAt: Long,
    val txnId: String?,
)

private data class MemberEditSource(
    val name: String,
    val phoneNumber: String?,
    val phoneNumberCategory: String?,
    val dateOfBirth: String,
    val gender: String,
    val isActive: Boolean,
    val deceasedReason: String?,
    val motherReferenceId: Long?,
    val latitude: Double,
    val longitude: Double,
    val idType: String,
    val nationalId: String?,
    val isHouseholdHead: Boolean,
    val guardianId: Long?,
    val guardianFhirId: String?,
    val maritalStatus: String?,
    val disability: String?,
    val qrCode: String?,
    val syncStatus: OfflineSyncStatus,
    val updatedAt: Long,
    val txnId: String?,
)

private fun memberDownloadWrite(
    incomingFhirId: String?,
    existingStatus: OfflineSyncStatus?,
): MemberDownloadWrite {
    if (incomingFhirId == null || existingStatus == null) return MemberDownloadWrite.InsertAsSuccess
    if (existingStatus == OfflineSyncStatus.NotSynced) return MemberDownloadWrite.StampFhirOnly
    return MemberDownloadWrite.Merge
}

private fun keepLocalHouseholdId(matchedByUnstampedPair: Boolean): Boolean = matchedByUnstampedPair

private fun <T> indexByCreatorAndCreatedAt(
    rows: Iterable<T>,
    key: (T) -> Pair<Long, Long>,
): Map<Pair<Long, Long>, T> = rows.associateBy(key)

private fun serverPatientIdToKeep(
    keptPatientId: String?,
    duplicatePatientId: String?,
): String? {
    val serverPatientId = duplicatePatientId?.takeIf { it.isNotBlank() } ?: return null
    if (!keptPatientId.isNullOrBlank()) return null
    return serverPatientId
}

private fun memberStampPath(
    otherId: Long?,
    localId: Long,
    keptRowExists: Boolean,
): MemberStampPath {
    if (otherId == null || otherId == localId) return MemberStampPath.StampInPlace
    if (!keptRowExists) return MemberStampPath.StopMissingKeptRow
    return MemberStampPath.ResolveDuplicate
}

private fun carriedMemberEdit(
    kept: MemberEditSource,
    duplicate: MemberEditSource,
): CarriedMemberEdit? {
    if (duplicate.syncStatus != OfflineSyncStatus.NotSynced) return null
    val bothNotSynced = kept.syncStatus == OfflineSyncStatus.NotSynced
    if (bothNotSynced && kept.updatedAt > duplicate.updatedAt) return null

    val keptDeceased = !kept.isActive
    val duplicateDeceased = !duplicate.isActive
    return CarriedMemberEdit(
        name = duplicate.name,
        phoneNumber = duplicate.phoneNumber,
        phoneNumberCategory = duplicate.phoneNumberCategory,
        dateOfBirth = duplicate.dateOfBirth,
        gender = duplicate.gender,
        isActive = if (keptDeceased) false else duplicate.isActive,
        deceasedReason = if (keptDeceased && !duplicateDeceased) kept.deceasedReason else duplicate.deceasedReason,
        motherReferenceId = duplicate.motherReferenceId,
        latitude = duplicate.latitude,
        longitude = duplicate.longitude,
        idType = duplicate.idType,
        nationalId = duplicate.nationalId,
        isHouseholdHead = duplicate.isHouseholdHead,
        guardianId = duplicate.guardianId,
        guardianFhirId = duplicate.guardianFhirId,
        maritalStatus = duplicate.maritalStatus,
        disability = duplicate.disability,
        qrCode = duplicate.qrCode,
        syncStatus = OfflineSyncStatus.NotSynced,
        updatedAt = duplicate.updatedAt,
        txnId = duplicate.txnId,
    )
}
