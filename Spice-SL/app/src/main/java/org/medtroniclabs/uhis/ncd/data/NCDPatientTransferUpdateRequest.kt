package org.medtroniclabs.uhis.ncd.data

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

data class NCDPatientTransferUpdateRequest(
    val id: Long,
    val rejectReason: String? = null,
    val transferStatus: String,
    val memberReference: String? = null,
    val provenance: ProvenanceDto = ProvenanceDto(),
    val transferSite: SiteObject? = null,
)
