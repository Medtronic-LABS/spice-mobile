package com.medtroniclabs.spice.ui.medicalreview.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.databinding.MedicalReviewHistoryPatinetFragmentBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.ui.AdvancedSearchActivity
import com.medtroniclabs.spice.ui.UIConstants.AssessmentUniqueID
import com.medtroniclabs.spice.ui.assessment.AssessmentHolderActivity
import com.medtroniclabs.spice.ui.medicalreview.InvestigationFragment
import com.medtroniclabs.spice.ui.medicalreview.MedicalReviewHistoryFragment
import com.medtroniclabs.spice.ui.medicalreview.PrescriptionFragment
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel

class PatientMedicalReviewHistory : Fragment() {

    lateinit var binding: MedicalReviewHistoryPatinetFragmentBinding

    private val viewModel: PatientDetailViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = MedicalReviewHistoryPatinetFragmentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initView()
    }

    private fun initView() {

        val bundle = Bundle().apply {
            putString(AssessmentHistoryFragment.TAG, AssessmentHistoryFragment.BP_TAG)
            putString(AssessmentHistoryFragmentUS.TAG, AssessmentHistoryFragmentUS.BP_TAG)
        }

        val bgBundle = Bundle().apply {
            putString(AssessmentHistoryFragment.TAG, AssessmentHistoryFragment.BG_TAG)
            putString(AssessmentHistoryFragmentUS.TAG, AssessmentHistoryFragmentUS.BG_TAG)
        }

        if (CommonUtils.isUS()) {
            replaceFragmentInId<AssessmentHistoryFragmentUS>(
                binding.patientBPHistory.id,
                bundle
            )
            replaceFragmentInId<AssessmentHistoryFragmentUS>(
                binding.patientBGHistory.id,
                bgBundle
            )
        } else {
            replaceFragmentInId<AssessmentHistoryFragment>(
                binding.patientBPHistory.id,
                bundle
            )
            replaceFragmentInId<AssessmentHistoryFragment>(
                binding.patientBGHistory.id,
                bgBundle

            )
        }
        val origin = if (arguments?.containsKey(DefinedParams.Origin) == true) arguments?.getString(
            DefinedParams.Origin
        ) else null
        if (CommonUtils.isNurse(onlyUS = true)){
            binding.btnStartAssessment.visibility = View.VISIBLE
            binding.patientClinicalReviewHistory.visibility = View.GONE
            binding.patientInvestigationHistory.visibility = View.GONE
            binding.patientPrescriptionHistory.visibility = View.GONE
            binding.patientLifeStyleHistory.visibility = View.GONE
        }else {
            binding.btnStartAssessment.visibility = View.GONE
            binding.patientClinicalReviewHistory.visibility = View.VISIBLE
            binding.patientInvestigationHistory.visibility = View.VISIBLE
            binding.patientPrescriptionHistory.visibility = View.VISIBLE
            binding.patientLifeStyleHistory.visibility = View.VISIBLE
            replaceFragmentInId<MedicalReviewHistoryFragment>(binding.patientClinicalReviewHistory.id, bundle = Bundle().apply {
                putBoolean(IntentConstants.isMedicalReviewSummary, true)
                putString(DefinedParams.Origin, origin)
            })
            replaceFragmentInId<PrescriptionFragment>(binding.patientPrescriptionHistory.id)
            replaceFragmentInId<InvestigationFragment>(binding.patientInvestigationHistory.id)
            replaceFragmentInId<LifeStyleFragment>(binding.patientLifeStyleHistory.id)
        }

        binding.btnStartAssessment.safeClickListener {
            viewModel.patientId?.let { patientId ->
                val intent = Intent(requireActivity(), AssessmentHolderActivity::class.java)
                intent.putExtra(DefinedParams.Patient_Id, patientId)
                startActivity(intent)
            }
        }
    }

    private inline fun <reified fragment : Fragment> replaceFragmentInId(
        id: Int? = null,
        bundle: Bundle? = null,
        tag: String? = null
    ) {
        childFragmentManager.commit {
            setReorderingAllowed(true)
            replace<fragment>(
                id ?: binding.patientClinicalReviewHistory.id,
                args = bundle,
                tag = tag
            )
        }
    }

}