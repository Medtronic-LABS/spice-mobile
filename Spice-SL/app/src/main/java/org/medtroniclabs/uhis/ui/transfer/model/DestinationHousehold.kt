package org.medtroniclabs.uhis.ui.transfer.model

data class DestinationHousehold(
    val id: String,
    val familyName: String,
    val head: String,
    val ss: String,
    val village: String,
    val number: String,
    val total: Int,
)

/**
 * Catchment households the member can move into, until destination search calls the server.
 */
object DestinationHouseholdCatalog {
    val households: List<DestinationHousehold> =
        listOf(
            household("dh1", "Akter Bari", "Lutfor Akter", "Marium Sultana", "Dakkhin Para", "HH-0103", 4),
            household("dh2", "Molla Niloy", "Nazma Molla", "Marium Sultana", "Dakkhin Para", "HH-0107", 2),
            household("dh3", "Talukder Bari", "Aklima Talukder", "Nasima Khatun", "Dakkhin Para", "HH-0111", 5),
            household("dh4", "Hawlader Bari", "Shahin Hawlader", "Joya Akter", "Sutipara", "HH-0212", 3),
            household("dh5", "Pramanik Bari", "Ruma Pramanik", "Joya Akter", "Sutipara", "HH-0215", 1),
            household("dh6", "Chowdhury Niloy", "Mizanur Chowdhury", "Nasima Khatun", "Uttar Para", "HH-0058", 4),
            household("dh7", "Sardar Bari", "Halima Sardar", "Marium Sultana", "Uttar Para", "HH-0061", 2),
        )

    private fun household(
        id: String,
        familyName: String,
        head: String,
        ss: String,
        village: String,
        number: String,
        total: Int,
    ) = DestinationHousehold(
        id = id,
        familyName = familyName,
        head = head,
        ss = ss,
        village = village,
        number = number,
        total = total,
    )
}
