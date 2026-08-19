package org.medtroniclabs.uhis.data.ncd

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

data class NCDPatientTransferUpdateRequest(
    val id: Long,
    val rejectReason: String? = null,
    val transferStatus: String,
    val memberReference: String? = null,
    val provenance: ProvenanceDto = ProvenanceDto(),
    val transferSite: SiteObject? = null,
)
