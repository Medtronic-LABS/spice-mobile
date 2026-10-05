package org.medtroniclabs.uhis.db.entity

object EntitiesName {
    const val HOUSEHOLD = "Household"
    const val HOUSEHOLD_MEMBER = "HouseholdMember"
    const val ASSESSMENT = "Assessment"

    // Table dropped in MIGRATION_12_13 (entity class and DAO are gone) - kept here because
    // SpiceDatabaseMigrationTest still needs the name to exercise older schema versions
    // (e.g. migrate9To10) where this table did exist.
    const val COMMUNITY_PROFILE = "CommunityProfile"
    const val PREGNANCY_DETAIL = "PregnancyDetail"
    const val CHILD_VISIT_DETAIL = "ChildVisitDetail"
    const val CONSENT_FORM = "ConsentForm"

    // Table dropped in MIGRATION_12_13 (entity class and DAO are gone) - kept here because
    // SpiceDatabaseMigrationTest still needs the name to exercise older schema versions
    // (e.g. migrate9To10) where this table did exist.
    const val RX_BUDDY_DETAILS = "RxBuddyDetails"

    // Table dropped in MIGRATION_12_13 (entity class and DAO are gone) - kept here because
    // SpiceDatabaseMigrationTest still needs the name to exercise older schema versions
    // (e.g. migrate9To10) where this table did exist.
    const val RX_BUDDY_FOLLOW_UP_ENTITY = "RxBuddyFollowUpEntity"
    const val MEMBER_ASSESSMENT_HISTORY_ENTITY = "MemberAssessmentHistory"

    const val FOLLOW_UP_CALL = "FollowUpCall"

    const val FOLLOW_UP = "FollowUp"

    const val CHIEF_DOM_ENTITY = "ChiefDomEntity"
    const val CLINICAL_WORKFLOW_CONDITION_ENTITY = "ClinicalWorkflowConditionEntity"
    const val CLINICAL_WORKFLOW_ENTITY = "ClinicalWorkflowEntity"
    const val CULTURES_ENTITY = "CulturesEntity"

    // Lowercase by design - distinct from the capitalized "DiagnosisEntity" table that used to
    // back the now-removed DiseaseCategoryItems entity (dropped in MIGRATION_12_13).
    const val DIAGNOSIS_ENTITY = "diagnosis"
    const val DISTRICT_ENTITY = "DistrictEntity"
    const val DIVISION_ENTITY = "DivisionEntity"
    const val DOSAGE_FREQUENCY = "dosage_frequency_entity"
    const val FORM_ENTITY = "FormEntity"
    const val HEALTH_FACILITY_ENTITY = "HealthFacilityEntity"
    const val LINKED_VILLAGE_ENTITY = "LinkedVillageEntity"
    const val MENTAL_HEALTH_ENTITY = "MentalHealthEntity"
    const val MENU_ENTITY = "MenuEntity"
    const val RISK_FACTOR_ENTITY = "RiskFactorEntity"
    const val SHASTHYA_KORMI_ENTITY = "ShasthyaKormiEntity"
    const val SHASTHYA_KORMI_LINKED_VILLAGE_ENTITY = "ShasthyaKormiLinkedVillageEntity"
    const val SHASTHYA_SHEBIKA_ENTITY = "ShasthyaShebikaEntity"
    const val SHASTHYA_SHEBIKA_LINKED_VILLAGE_ENTITY = "ShasthyaShebikaLinkedVillageEntity"
    const val SHORTAGE_REASON_ENTITY = "shortageReason"

    // SignsAndSymptomsEntity's table - confusingly also named "SymptomEntity", distinct from the
    // unrelated SymptomEntity class's own table (SYMPTOM_ENTITY below, "Symptom").
    const val SIGNS_AND_SYMPTOMS_ENTITY = "SymptomEntity"
    const val SUB_VILLAGE_ENTITY = "SubVillageEntity"

    // SymptomEntity's table - see the note on SIGNS_AND_SYMPTOMS_ENTITY above.
    const val SYMPTOM_ENTITY = "Symptom"

    const val UNIT_METRIC_ENTITY = "unit_metric_entity"
    const val USER_PROFILE_ENTITY = "UserProfileEntity"
    const val VILLAGE_ENTITY = "VillageEntity"
}
