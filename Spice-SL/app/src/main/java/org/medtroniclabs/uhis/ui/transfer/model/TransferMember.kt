package org.medtroniclabs.uhis.ui.transfer.model

data class TransferService(
    val name: String,
    val date: String,
    val status: String,
)

data class TransferMember(
    val name: String,
    val gender: String,
    val age: Int,
    val village: String,
    val isExternal: Boolean,
    val isHouseholdHead: Boolean,
    val mobile: String,
    val nid: String,
    val householdHead: String,
    val registrationDate: String,
    val sk: String,
    val ss: String,
    val totalInHousehold: Int,
    val services: List<TransferService>,
)

/**
 * Hardcoded member used until member search returns a real result.
 */
object TransferMemberSample {
    val shirinAktar =
        TransferMember(
            name = "Shirin Aktar",
            gender = "Female",
            age = 31,
            village = "Sutipara",
            isExternal = true,
            isHouseholdHead = true,
            mobile = "+880 1811-778899",
            nid = "19950145632100567",
            householdHead = "Shirin Aktar",
            registrationDate = "30-08-2021",
            sk = "Selva (You)",
            ss = "Joya Akter",
            totalInHousehold = 2,
            services =
                listOf(
                    TransferService(
                        name = "PNC Visit 2",
                        date = "24-05-2026",
                        status = "Completed",
                    ),
                ),
        )
}
