package org.medtroniclabs.uhis.formgeneration.source

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams
import java.io.File

/**
 * UHIS-3404: the policy knows all 17 forms, names the same assets the repositories load, and only forms whose
 * bundled asset exists can be switched to the server.
 */
class FormSourcePolicyTest {
    private val assets = File("src/main/assets")

    @Test
    fun itKnowsAllSeventeenFormsAndEachBundledAssetExists() {
        assertEquals(17, FormSourcePolicy.bundledAssetOf.size)
        FormSourcePolicy.bundledAssetOf.forEach { (key, asset) ->
            assertTrue("$key -> $asset.json", File(assets, "$asset.json").isFile)
        }
    }

    @Test
    fun itNamesTheSameAssetsTheRepositoriesLoad() {
        val expected = mapOf(
            FormSourcePolicy.ANC to AssessmentDefinedParams.RMNCH_ANC_FORM,
            FormSourcePolicy.PNC_MOTHER to AssessmentDefinedParams.RMNCH_PNC_FORM,
            FormSourcePolicy.PNC_CHILD to AssessmentDefinedParams.RMNCH_CHILD_VISIT_FORM,
            FormSourcePolicy.FAMILY_PLANNING to AssessmentDefinedParams.FAMILY_PLANNING_FORM,
            FormSourcePolicy.PW_PROFILE to AssessmentDefinedParams.PREGNANT_WOMEN_PROFILE_FORM,
            FormSourcePolicy.PREGNANCY_OUTCOME to AssessmentDefinedParams.PREGNANCY_OUTCOME_FORM,
            FormSourcePolicy.NCD to MenuConstants.NCD_MENU_ID,
            FormSourcePolicy.EYE_CARE to AssessmentDefinedParams.EYE_CARE_FORM,
            FormSourcePolicy.CATARACT to AssessmentDefinedParams.CATARACT_FORM,
            FormSourcePolicy.OTHER_SERVICES to AssessmentDefinedParams.OTHER_SERVICES_FORM,
            FormSourcePolicy.HOUSEHOLD_REGISTRATION to DefinedParams.HOUSEHOLD_REGISTRATION,
            FormSourcePolicy.HOUSEHOLD_MEMBER_REGISTRATION to DefinedParams.HOUSEHOLD_MEMBER_REGISTRATION_FORM,
            FormSourcePolicy.EXTERNAL_MEMBER_REGISTRATION to DefinedParams.EXTERNAL_MEMBER_REGISTRATION,
            FormSourcePolicy.REGISTRATION to DefinedParams.Registration,
            FormSourcePolicy.NCD_SUMMARY to AssessmentDefinedParams.NCD_SUMMARY,
            FormSourcePolicy.ANC_SUMMARY to AssessmentDefinedParams.RMNCH_ANC_SUMMARY,
            FormSourcePolicy.PNC_SUMMARY to AssessmentDefinedParams.RMNCH_PNC_SUMMARY,
        )
        assertEquals(expected, FormSourcePolicy.bundledAssetOf)
    }

    @Test
    fun theFormKeysAreTheServersFormTypes() {
        // the same names as form_meta.form_type (UHIS-3396 / UHIS-3397); a wrong key would never find its server copy
        assertEquals(
            setOf(
                "anc",
                "pncMother",
                "pncChild",
                "family_planning",
                "pwProfile",
                "pregnancyOutcome",
                "ncd",
                "eye_care",
                "cataract",
                "other_services",
                "household_registration",
                "household_member_registration",
                "external_member_registration",
                "registration",
                "ncd_summary",
                "rmnch_anc_summary",
                "rmnch_pnc_summary",
            ),
            FormSourcePolicy.bundledAssetOf.keys,
        )
    }

    @Test
    fun everyFormIsServedFromTheServerAfterWaveFour() {
        val served = setOf(
            // wave 1 (UHIS-3405)
            "family_planning",
            "pwProfile",
            "other_services",
            "eye_care",
            // wave 2 (UHIS-3406)
            "household_registration",
            "household_member_registration",
            "external_member_registration",
            "registration",
            // wave 3 (UHIS-3407)
            "ncd",
            "ncd_summary",
            "cataract",
            "pregnancyOutcome",
            // wave 4 (UHIS-3408)
            "anc",
            "pncMother",
            "pncChild",
            "rmnch_anc_summary",
            "rmnch_pnc_summary",
        )
        assertEquals(served, FormSourcePolicy.serverFormKeys())
        assertEquals(FormSourcePolicy.bundledAssetOf.keys, served)
        FormSourcePolicy.bundledAssetOf.keys.forEach { key ->
            val expected = if (key in served) FormSource.SERVER else FormSource.BUNDLED
            assertEquals(key, expected, FormSourcePolicy.sourceOf(key))
        }
    }

    @Test
    fun onlyKnownFormsCanBeServedFromTheServerAndAFormNotListedIsBundled() {
        assertTrue(FormSourcePolicy.bundledAssetOf.keys.containsAll(FormSourcePolicy.serverFormKeys()))
        assertEquals(FormSource.BUNDLED, FormSourcePolicy.sourceOf("not_a_form"))
    }
}
