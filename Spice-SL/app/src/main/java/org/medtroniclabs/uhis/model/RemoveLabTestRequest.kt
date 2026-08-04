package org.medtroniclabs.uhis.model

import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto

class RemoveLabTestRequest(val id: String, val provenance: ProvenanceDto = ProvenanceDto())
