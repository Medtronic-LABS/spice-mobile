package org.medtroniclabs.uhis.data.ncd

import org.medtroniclabs.uhis.data.registration.PatientModel

data class ScreeningPatientResponse(var message: String, val entity: PatientModel)
