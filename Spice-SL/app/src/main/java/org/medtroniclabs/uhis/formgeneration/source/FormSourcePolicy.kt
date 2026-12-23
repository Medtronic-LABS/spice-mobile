package org.medtroniclabs.uhis.formgeneration.source

/**
 * Where a clinical form is read from.
 */
enum class FormSource {
    /** The copy bundled in the APK (a JSON file in the assets folder). */
    BUNDLED,

    /** The copy downloaded from the server and kept in Room (`FormEntity`). */
    SERVER,
}

/**
 * The form keys, and which of them are read from the server.
 *
 * A key is the server's `form_meta.form_type`, which is also the asset name's counterpart for the forms the
 * app bundles. Every form starts as [FormSource.BUNDLED]: a form moves to the server only in its wave
 * (UHIS-3405 to UHIS-3408), and only after [FormSourceResolver] and the golden snapshot test
 * (`FormGoldenSnapshotTest`) pass for it.
 */
object FormSourcePolicy {
    const val ANC = "anc"
    const val PNC_MOTHER = "pncMother"
    const val PNC_CHILD = "pncChild"
    const val FAMILY_PLANNING = "family_planning"
    const val PW_PROFILE = "pwProfile"
    const val PREGNANCY_OUTCOME = "pregnancyOutcome"
    const val NCD = "ncd"
    const val EYE_CARE = "eye_care"
    const val CATARACT = "cataract"
    const val OTHER_SERVICES = "other_services"
    const val HOUSEHOLD_REGISTRATION = "household_registration"
    const val HOUSEHOLD_MEMBER_REGISTRATION = "household_member_registration"
    const val EXTERNAL_MEMBER_REGISTRATION = "external_member_registration"
    const val REGISTRATION = "registration"
    const val NCD_SUMMARY = "ncd_summary"
    const val ANC_SUMMARY = "rmnch_anc_summary"
    const val PNC_SUMMARY = "rmnch_pnc_summary"

    /**
     * Every form key the app knows, with the bundled asset it falls back to (without `.json`).
     */
    val bundledAssetOf: Map<String, String> = mapOf(
        ANC to "rmnch_anc_visit",
        PNC_MOTHER to "rmnch_pnc_visit",
        PNC_CHILD to "rmnch_childhood_visit",
        FAMILY_PLANNING to "family_planning_form",
        PW_PROFILE to "pregnancy_woman_profile",
        PREGNANCY_OUTCOME to "pregnancy_outcome_workflow_form",
        NCD to "ncd",
        EYE_CARE to "eye_care",
        CATARACT to "cataract",
        OTHER_SERVICES to "other_services_workflow_form",
        HOUSEHOLD_REGISTRATION to "household_registration",
        HOUSEHOLD_MEMBER_REGISTRATION to "member_registration",
        EXTERNAL_MEMBER_REGISTRATION to "external_member_registration",
        REGISTRATION to "registration",
        NCD_SUMMARY to "ncd_summary",
        ANC_SUMMARY to "rmnch_anc_summary",
        PNC_SUMMARY to "rmnch_pnc_summary",
    )

    /**
     * The forms read from the server. A key is added here only with its golden snapshot passing and a device check.
     *
     * - Wave 1 (UHIS-3405): family planning, pregnancy woman profile, other services, eye care.
     * - Wave 2 (UHIS-3406): household, member and external member registration, and the community
     *   patient-edit form (`registration`).
     * - Wave 3 (UHIS-3407): NCD and its summary, cataract, pregnancy outcome.
     * - Wave 4 (UHIS-3408): ANC, PNC (mother and child) and the ANC and PNC summaries. With this wave all 17 forms
     *   are read from the server.
     */
    private val serverForms: Set<String> = setOf(
        FAMILY_PLANNING,
        PW_PROFILE,
        OTHER_SERVICES,
        EYE_CARE,
        HOUSEHOLD_REGISTRATION,
        HOUSEHOLD_MEMBER_REGISTRATION,
        EXTERNAL_MEMBER_REGISTRATION,
        REGISTRATION,
        NCD,
        NCD_SUMMARY,
        CATARACT,
        PREGNANCY_OUTCOME,
        ANC,
        PNC_MOTHER,
        PNC_CHILD,
        ANC_SUMMARY,
        PNC_SUMMARY,
    )

    /**
     * Returns where the form with this key is read from.
     *
     * @param formType the form type, one of the constants above
     * @return [FormSource.SERVER] when the form's wave is switched on, otherwise [FormSource.BUNDLED]
     */
    fun sourceOf(formType: String): FormSource = if (formType in serverForms) FormSource.SERVER else FormSource.BUNDLED

    /**
     * Returns the form keys currently read from the server.
     */
    fun serverFormKeys(): Set<String> = serverForms
}
