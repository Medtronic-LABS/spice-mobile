package org.medtroniclabs.uhis.ui.assessment.referrallogic

import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams.FACILITY_TYPE_UPAZILA

object NcdReferralFacilityPolicy {
    fun showsNearestPhuReferredTo(
        isNcd360Facility: Boolean,
        hideForRole: Boolean,
        hideNearestPhuForUpazilaReferral: Boolean,
        referralFacilityType: String,
    ): Boolean =
        isNcd360Facility &&
            !hideForRole &&
            (!hideNearestPhuForUpazilaReferral || referralFacilityType != FACILITY_TYPE_UPAZILA)
}
