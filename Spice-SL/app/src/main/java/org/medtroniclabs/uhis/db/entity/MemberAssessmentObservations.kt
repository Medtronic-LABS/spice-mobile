package org.medtroniclabs.uhis.db.entity

data class MemberAssessmentObservations(
    val height: String? = null,
    val weight: String? = null,
    val bp: String? = null,
    val bg: String? = null,
    val bgType: String? = null,
    val gravida: String? = null,
    val parity: String? = null,
    val modeOfDelivery: String? = null,
    val anyComplicationsDuringDelivery: String? = null,
    val complicationsDuringDelivery: String? = null,
    val ancVisitNumber: String? = null,
    val fundalHeight: String? = null,
    val hemoglobin: String? = null,
    val pncVisitNumber: String? = null,
    val familyPlanningMethods: String? = null,
    val desireForChildrenInFuture: String? = null,
    val numberOfLivingChildren: String? = null,
    val ancVisitsOtherProviders: String? = null,
    val liveBirthNumbers: String? = null,
    val stillbirthNumbers: String? = null,
    val maternalDeath: String? = null,
    val abortion: String? = null,
    val newbornDeathNumbers: String? = null,
    val pregnancyEpisodeId: String? = null,
    // Pregnant women profile
    val lastMenstrualPeriod: String? = null,
    val estimatedDeliveryDate: String? = null,
    val ageOfLastChild: String? = null,
    // Anc
    val pregnantWomanExistingIllness: String? = null, // JSON string of list
    val highRiskPregnantWoman: String? = null, // JSON string of map
    val gapsInAnc: String? = null, // JSON string of list
    val bmi: String? = null,
    // Pnc
    val pncIllness: String? = null, // JSON string of map
    val highRiskMother: String? = null, // JSON string of map
    val gapsInPnc: String? = null, // JSON string of list
    // Pregnancy outcome
    val dateOfDelivery: String? = null,
    val typeOfAbortion: String? = null,
    // Childhood visit
    val childVisitNo: String? = null,
    val childCongenitalDefect: String? = null,
    val heartAttack: String? = null,
    val stroke: String? = null,
    val kidneyDisease: String? = null,
    val copd: String? = null,
    val confirmDiagnosis: String? = null,
    val ncdPatientStatus: String? = null,
    val cvdRiskScore: String? = null,
    val cvdRiskLevel: String? = null,
)
