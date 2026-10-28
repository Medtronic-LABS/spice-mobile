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
    val householdName: String = "",
    val registrationDate: String,
    val sk: String,
    val ss: String,
    val totalInHousehold: Int,
    val services: List<TransferService>,
)

/**
 * Prototype members used until member search calls the server.
 * Records match the villages in the transfer location cascade.
 */
object TransferMemberCatalog {
    private val members: List<TransferMember> =
        listOf(
            member(
                name = "Rahima Begum",
                gender = "Female",
                age = 34,
                village = "Char Goaljan",
                isExternal = false,
                isHouseholdHead = true,
                mobile = "+880 1712-334455",
                nid = "19920145632100123",
                householdHead = "Rahima Begum",
                registrationDate = "14-03-2021",
                sk = "Jamal Uddin",
                ss = "Nasrin Akter",
                totalInHousehold = 3,
                services =
                    listOf(
                        service("ANC Visit 3", "02-05-2026"),
                        service("Tetanus Vaccination", "18-04-2026"),
                        service("NCD Screening", "22-01-2026"),
                    ),
            ),
            member(
                name = "Karim Sheikh",
                gender = "Male",
                age = 38,
                village = "Char Goaljan",
                isExternal = false,
                isHouseholdHead = false,
                mobile = "+880 1812-556677",
                nid = "19880145632100098",
                householdHead = "Rahima Begum",
                registrationDate = "14-03-2021",
                sk = "Jamal Uddin",
                ss = "Nasrin Akter",
                totalInHousehold = 3,
                services = listOf(service("NCD Follow-up", "10-02-2026")),
            ),
            member(
                name = "Forida Yasmin",
                gender = "Female",
                age = 61,
                village = "Char Goaljan",
                isExternal = false,
                isHouseholdHead = true,
                mobile = "+880 1912-998877",
                nid = "19650145632100045",
                householdHead = "Forida Yasmin",
                householdName = "Yasmin Bari",
                registrationDate = "02-11-2019",
                sk = "Jamal Uddin",
                ss = "Nasrin Akter",
                totalInHousehold = 1,
                services =
                    listOf(
                        service("Eye Care — Cataract Screening", "15-05-2026"),
                        service("NCD Screening", "30-01-2026"),
                    ),
            ),
            member(
                name = "Anwara Khatun",
                gender = "Female",
                age = 23,
                village = "Char Goaljan",
                isExternal = true,
                isHouseholdHead = false,
                mobile = "+880 1711-223344",
                nid = "20030145632100076",
                householdHead = "Salma Begum",
                registrationDate = "19-06-2025",
                sk = "Jamal Uddin",
                ss = "Nasrin Akter",
                totalInHousehold = 2,
                services = listOf(service("PNC Visit 1", "28-05-2026")),
            ),
            member(
                name = "Jashim Mia",
                gender = "Male",
                age = 45,
                village = "Gaddimari",
                isExternal = false,
                isHouseholdHead = true,
                mobile = "+880 1611-887766",
                nid = "19810145632100012",
                householdHead = "Jashim Mia",
                registrationDate = "08-09-2020",
                sk = "Rofiqul Islam",
                ss = "Pervin Akter",
                totalInHousehold = 2,
                services = listOf(service("TB DOT Adherence Check", "20-05-2026")),
            ),
            // Second person in Jashim Mia's household so the head-reassignment dropdown is not empty.
            member(
                name = "Rokeya Begum",
                gender = "Female",
                age = 38,
                village = "Gaddimari",
                isExternal = false,
                isHouseholdHead = false,
                mobile = "+880 1611-887700",
                nid = "19880145632100013",
                householdHead = "Jashim Mia",
                registrationDate = "08-09-2020",
                sk = "Rofiqul Islam",
                ss = "Pervin Akter",
                totalInHousehold = 2,
                services = listOf(service("NCD Screening", "12-04-2026")),
            ),
            member(
                name = "Aminul Islam",
                gender = "Male",
                age = 29,
                village = "Jagatberh",
                isExternal = false,
                isHouseholdHead = true,
                mobile = "+880 1511-220033",
                nid = "19970145632100201",
                householdHead = "Aminul Islam",
                registrationDate = "11-01-2022",
                sk = "Habib Mollah",
                ss = "Shilpi Rani",
                totalInHousehold = 2,
                services = listOf(service("Malaria RDT", "05-06-2026")),
            ),
            member(
                name = "Rupali Khatun",
                gender = "Female",
                age = 27,
                village = "Tabakpur",
                isExternal = false,
                isHouseholdHead = true,
                mobile = "+880 1311-440099",
                nid = "19990145632100333",
                householdHead = "Rupali Khatun",
                householdName = "Khatun Bari",
                registrationDate = "19-07-2023",
                sk = "Sahab Uddin",
                ss = "Mukta Begum",
                totalInHousehold = 1,
                services = listOf(service("ANC Visit 1", "12-06-2026")),
            ),
            member(
                name = "Habibur Rahman",
                gender = "Male",
                age = 52,
                village = "Bashbari",
                isExternal = false,
                isHouseholdHead = true,
                mobile = "+880 1911-665544",
                nid = "19740145632100456",
                householdHead = "Habibur Rahman",
                registrationDate = "23-02-2018",
                sk = "Selva (You)",
                ss = "Joya Akter",
                totalInHousehold = 3,
                services = listOf(service("NCD Screening", "01-06-2026")),
            ),
            member(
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
                services = listOf(service("PNC Visit 2", "24-05-2026")),
            ),
            member(
                name = "Delwar Hossain",
                gender = "Male",
                age = 40,
                village = "Mograpara",
                isExternal = false,
                isHouseholdHead = true,
                mobile = "+880 1711-990011",
                nid = "19860145632100678",
                householdHead = "Delwar Hossain",
                registrationDate = "15-04-2019",
                sk = "Belal Hosen",
                ss = "Farida Yeasmin",
                totalInHousehold = 2,
                services = listOf(service("TB DOT Adherence Check", "03-06-2026")),
            ),
        )

    /**
     * Returns members who live in [village] and match the optional gender and age filters.
     */
    fun search(
        village: String,
        gender: GenderFilter,
        ageRange: AgeRangeFilter,
    ): List<TransferMember> =
        members.filter { member ->
            member.village == village && gender.matches(member.gender) && ageRange.matches(member.age)
        }

    /**
     * Builds the New Household Head dropdown on Member Details.
     *
     * Returns other sample members who share [member]'s village and household head,
     * excluding [member]. Sample-only until real household members are loaded from Room.
     */
    fun remainingHouseholdMembers(member: TransferMember): List<TransferMember> =
        members.filter { other ->
            other.name != member.name &&
                other.village == member.village &&
                other.householdHead == member.householdHead
        }

    private fun service(
        name: String,
        date: String,
    ) = TransferService(name = name, date = date, status = "Completed")

    private fun member(
        name: String,
        gender: String,
        age: Int,
        village: String,
        isExternal: Boolean,
        isHouseholdHead: Boolean,
        mobile: String,
        nid: String,
        householdHead: String,
        householdName: String = "",
        registrationDate: String,
        sk: String,
        ss: String,
        totalInHousehold: Int,
        services: List<TransferService>,
    ) = TransferMember(
        name = name,
        gender = gender,
        age = age,
        village = village,
        isExternal = isExternal,
        isHouseholdHead = isHouseholdHead,
        mobile = mobile,
        nid = nid,
        householdHead = householdHead,
        householdName = householdName,
        registrationDate = registrationDate,
        sk = sk,
        ss = ss,
        totalInHousehold = totalInHousehold,
        services = services,
    )
}
