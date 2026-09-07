package org.medtroniclabs.uhis.ui.assessment.referrallogic

import android.content.Context
import org.medtroniclabs.uhis.appextensions.getStringForLocale
import org.medtroniclabs.uhis.ui.assessment.OtherServices
import org.medtroniclabs.uhis.ui.assessment.referrallogic.utils.ReferralStatus
import java.util.Locale

/**
 * Complete referral outcome produced from one Other Services form submission.
 *
 * @property referralStatus `Referred` when at least one L1-L8 rule matches; otherwise `null`.
 * @property skFacingMessage localized result banner shown on the summary screen.
 * @property matchedLogicIds all matched rule IDs, retained in evaluation order.
 * @property facilityOptions ordered, de-duplicated facilities for all matched rules.
 * @property serviceHistoryReason comma-separated version of [referralReasons].
 * @property referralReasons reasons stored with the assessment and service-history record.
 */
data class OtherServicesReferralResult(
    val referralStatus: String?,
    val skFacingMessage: String,
    val matchedLogicIds: List<String>,
    val facilityOptions: List<String>,
    val serviceHistoryReason: String,
    val referralReasons: ArrayList<String>,
)

/**
 * Evaluates Other Services screening answers against referral rules L1-L8.
 *
 * This class does not render the form or persist data. Its responsibility is to convert the
 * submitted answer map into a deterministic referral result consumed by the form, summary,
 * assessment persistence, and service-history flows.
 */
class OtherServicesReferralEvaluator {
    /**
     * Evaluates a submitted form result.
     *
     * Expected Yes/No values are read through [isYes], so string casing does not affect matching.
     * A nullable [context] keeps the evaluator usable in local unit tests; user-facing messages
     * fall back to their default English text when a context is unavailable.
     *
     * @param map flat form result keyed by the stable IDs in [OtherServices].
     * @param context optional Android context used to resolve localized messages and reason text.
     */
    fun evaluate(
        map: HashMap<String, Any>,
        context: Context? = null,
    ): OtherServicesReferralResult {
        /*
         * Normalize the referral-driving questions once. Q14 is handled later while building the
         * reason list because it records free text but does not independently trigger referral.
         */
        val q1 = isYes(map, OtherServices.Q1_FEVER)
        val q2 = isYes(map, OtherServices.Q2_DIARRHEA)
        val q3 = isYes(map, OtherServices.Q3_HEADACHE_FEVER)
        val q4 = isYes(map, OtherServices.Q4_BLISTERS_RASHES)
        val q5 = isYes(map, OtherServices.Q5_COUGH)
        val q6 = isYes(map, OtherServices.Q6_CHEST_WALL)
        val q7 = isYes(map, OtherServices.Q7_RAPID_BREATHING)
        val q8 = isYes(map, OtherServices.Q8_CONVULSIONS)
        val q9 = isYes(map, OtherServices.Q9_ITCHING)
        val q10 = isYes(map, OtherServices.Q10_COUGH_TWO_WEEKS)
        val q11 = isYes(map, OtherServices.Q11_WEIGHT_LOSS)
        val q12 = isYes(map, OtherServices.Q12_AFTERNOON_FEVER)
        val q13 = isYes(map, OtherServices.Q13_EYE_PROBLEM)

        val matched = linkedSetOf<String>()

        /*
         * L1: prolonged cough, or the combination of rapid weight loss and afternoon/evening
         * fever. The longer expression is equivalent to `q10 || (q11 && q12)`.
         */
        if (q10 || (q10 && q11) || (q10 && q12) || (q11 && q12)) {
            matched.add(OtherServices.LOGIC_L1)
        }

        // L2: chest-wall indrawing, or rapid breathing together with fever.
        if (q6 || (q7 && q1)) {
            matched.add(OtherServices.LOGIC_L2)
        }

        // L3: cough with fever, or rapid breathing on its own.
        if ((q5 && q1) || q7) {
            matched.add(OtherServices.LOGIC_L3)
        }

        /*
         * L4: severe headache with fever. The compound branch also checks convulsions and
         * diarrhea, but because both branches require q3 the current expression simplifies to q3.
         */
        if (q3 || (q3 && q8 && q2)) {
            matched.add(OtherServices.LOGIC_L4)
        }

        // L5: diarrhea or vomiting. The additional q1 branch is already covered by q2.
        if (q2 || (q2 && q1)) {
            matched.add(OtherServices.LOGIC_L5)
        }

        // L6: fluid-filled blisters or red rashes. The q1 branch is already covered by q4.
        if (q4 || (q4 && q1)) {
            matched.add(OtherServices.LOGIC_L6)
        }

        // L7: itching, including the night-time or household-member pattern in the form question.
        if (q9) {
            matched.add(OtherServices.LOGIC_L7)
        }

        // L8: any reported eye problem.
        if (q13) {
            matched.add(OtherServices.LOGIC_L8)
        }

        // Merge facilities across every match before selecting the highest-priority banner.
        val facilityOptions = dedupeFacilities(matched)

        /*
         * L1 always receives the TB-specific message, even if another rule also matched.
         * All other referrals use the generic message; no matches produce Not Referred.
         */
        val skFacingMessage =
            when {
                matched.contains(OtherServices.LOGIC_L1) -> OtherServices.tbReferralMessage(context)
                matched.isNotEmpty() -> OtherServices.genericReferralMessage(context)
                else -> OtherServices.notReferredMessage(context)
            }

        // Q14 contributes its trimmed free-text description instead of a predefined reason.
        val othersDescription = map[OtherServices.Q14_OTHERS_DESCRIPTION]?.toString()?.trim()
        val serviceHistoryReason =
            buildServiceHistoryReason(map, matched.isNotEmpty(), othersDescription, context)

        // A missing match is represented by null rather than a separate NotReferred enum value.
        val referralStatus =
            if (matched.isEmpty()) {
                null
            } else {
                ReferralStatus.Referred.name
            }

        return OtherServicesReferralResult(
            referralStatus = referralStatus,
            skFacingMessage = skFacingMessage,
            matchedLogicIds = matched.toList(),
            facilityOptions = facilityOptions,
            serviceHistoryReason = serviceHistoryReason,
            referralReasons = buildReferralReasonList(map, matched.isNotEmpty(), othersDescription, context),
        )
    }

    /**
     * Produces the display-ready reason stored for service-history presentation.
     *
     * Referred assessments join all individual reasons with commas. Non-referred assessments use
     * the localized Not Referred label so history never receives an empty reason.
     */
    private fun buildServiceHistoryReason(
        map: HashMap<String, Any>,
        referred: Boolean,
        othersDescription: String?,
        context: Context?,
    ): String {
        if (!referred) {
            return OtherServices.notReferredMessage(context)
        }
        return buildReferralReasonList(map, referred = true, othersDescription = othersDescription, context = context)
            .joinToString(", ")
    }

    /**
     * Builds the ordered reason list persisted in [org.medtroniclabs.uhis.db.entity.AssessmentEntity].
     *
     * Only questions answered Yes are included. Q1-Q13 resolve to canonical English strings so
     * synced clinical data is language-independent. Q14 uses the user's description when present.
     */
    private fun buildReferralReasonList(
        map: HashMap<String, Any>,
        referred: Boolean,
        othersDescription: String?,
        context: Context?,
    ): ArrayList<String> {
        if (!referred) {
            return arrayListOf(OtherServices.notReferredMessage(context))
        }
        val reasons = arrayListOf<String>()
        OtherServices.QUESTION_FIELD_IDS.forEach { questionId ->
            // Skip No, absent, and unrecognized values without adding placeholder text.
            if (!isYes(map, questionId)) return@forEach
            val reason =
                when (questionId) {
                    // “Others” is meaningful only through the accompanying description.
                    OtherServices.Q14_OTHERS -> {
                        othersDescription?.takeIf { it.isNotBlank() }
                    }

                    else -> {
                        // Always persist the English clinical reason, regardless of the UI locale.
                        OtherServices.reasonStringResId(questionId)?.let { stringResId ->
                            context?.getStringForLocale(stringResId, Locale.ENGLISH)
                        }
                    }
                }
            reason?.let { reasons.add(it) }
        }
        return reasons
    }

    /**
     * Combines facility lists for all matches while retaining their first-seen order.
     *
     * A [LinkedHashSet] prevents facilities shared by multiple rules from appearing more than once
     * in the summary-screen spinner.
     */
    private fun dedupeFacilities(matchedLogicIds: Set<String>): List<String> {
        val facilities = linkedSetOf<String>()
        matchedLogicIds.forEach { logicId ->
            facilitiesForLogic(logicId).forEach { facilities.add(it) }
        }
        return facilities.toList()
    }

    /** Maps one matched rule to its ordered list of allowed referral facilities. */
    private fun facilitiesForLogic(logicId: String): List<String> =
        when (logicId) {
            // L1: TB evaluation pathway.
            OtherServices.LOGIC_L1 -> {
                listOf(
                    OtherServices.FACILITY_TB_DIAGNOSTIC,
                    OtherServices.FACILITY_UPAZILA,
                )
            }

            // L2: urgent facility assessment pathway.
            OtherServices.LOGIC_L2 -> {
                listOf(
                    OtherServices.FACILITY_UPAZILA,
                    OtherServices.FACILITY_DISTRICT,
                )
            }

            // L3: physician or hospital assessment pathway.
            OtherServices.LOGIC_L3 -> {
                listOf(
                    OtherServices.FACILITY_PHYSICIAN,
                    OtherServices.FACILITY_UPAZILA,
                    OtherServices.FACILITY_DISTRICT,
                )
            }

            // L4: facility assessment pathway for severe headache with fever.
            OtherServices.LOGIC_L4 -> {
                listOf(
                    OtherServices.FACILITY_UPAZILA,
                    OtherServices.FACILITY_DISTRICT,
                )
            }

            // L5: broad pathway ranging from community care to district hospital.
            OtherServices.LOGIC_L5 -> {
                listOf(
                    OtherServices.FACILITY_COMMUNITY_CLINIC,
                    OtherServices.FACILITY_UHFWC,
                    OtherServices.FACILITY_PHYSICIAN,
                    OtherServices.FACILITY_UPAZILA,
                    OtherServices.FACILITY_DISTRICT,
                )
            }

            // L6: physician or hospital assessment pathway for skin findings.
            OtherServices.LOGIC_L6 -> {
                listOf(
                    OtherServices.FACILITY_PHYSICIAN,
                    OtherServices.FACILITY_UPAZILA,
                    OtherServices.FACILITY_DISTRICT,
                )
            }

            // L7: physician or hospital assessment pathway for itching.
            OtherServices.LOGIC_L7 -> {
                listOf(
                    OtherServices.FACILITY_PHYSICIAN,
                    OtherServices.FACILITY_UPAZILA,
                    OtherServices.FACILITY_DISTRICT,
                )
            }

            // L8: PSP camp or hospital eye-assessment pathway.
            OtherServices.LOGIC_L8 -> {
                listOf(
                    OtherServices.FACILITY_PSP_CAMP,
                    OtherServices.FACILITY_UPAZILA,
                    OtherServices.FACILITY_DISTRICT,
                )
            }

            // Unknown rule IDs intentionally contribute no facility options.
            else -> {
                emptyList()
            }
        }

    /** Returns true only when the value exists and represents Yes, ignoring character case. */
    private fun isYes(
        map: HashMap<String, Any>,
        key: String,
    ): Boolean = map[key]?.toString()?.equals("yes", ignoreCase = true) == true
}
