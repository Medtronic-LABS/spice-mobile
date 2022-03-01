package com.mdtlabs.ncd.ui.medicalreview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.FragmentMedicalSummaryBinding
import com.mdtlabs.ncd.ui.BaseFragment

class MedicalSummaryFragment: BaseFragment() {

    private lateinit var binding: FragmentMedicalSummaryBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentMedicalSummaryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupFragmentViewTitles()
        setupData()
    }

    private fun setupFragmentViewTitles() {
        binding.nationalID.tvTitle.text = getString(R.string.national_id)
        binding.cvdRisk.tvTitle.text = getString(R.string.cvd_risk)
        binding.programID.tvTitle.text = getString(R.string.program_id)
        binding.diagnoses.tvTitle.text = getString(R.string.diagnoses)
        binding.clinicianName.tvTitle.text = getString(R.string.clinician_name)
        binding.dateOfReview.tvTitle.text = getString(R.string.date_of_review)
        binding.designation.tvTitle.text = getString(R.string.designation)
        binding.signature.tvTitle.text = getString(R.string.signature)
        binding.details.chiefComplaints.tvTitle.text = getString(R.string.chief_complaints)
        binding.details.clinicalNotes.tvTitle.text = getString(R.string.clinical_notes)
        binding.details.physicalExaminations.tvTitle.text = getString(R.string.physical_examinations)
        binding.details.labTestReferred.tvTitle.text = getString(R.string.lab_test_referred)
        binding.details.prescribedMedicine.tvTitle.text = getString(R.string.prescribed_medicine)
        binding.details.tvNextFollowTitle.text = getString(R.string.next_follow_up)
    }

    // TODO("Need to remove this static data later.")
    private fun setupData() {
        binding.tvPatientName.text = "Akinyi Otieno - 32 - Female"
        binding.nationalID.tvDescription.text = "234881234"
        binding.cvdRisk.tvDescription.text = "27%- High"
        binding.programID.tvDescription.text = "382031"
        binding.diagnoses.tvDescription.text = "DMT 2, HTN"
        binding.clinicianName.tvDescription.text = "Dr Makena Ruto"
        binding.dateOfReview.tvDescription.text = "22 Jan, 2022"
        binding.designation.tvDescription.text = "Endocrinologist"
        binding.signature.tvDescription.text = ""
        binding.details.chiefComplaints.tvDescription.text = "Focal weakness and blurring of vision"
        binding.details.clinicalNotes.tvDescription.text = "Asked the patient to get tested for mutliple sclerosis."
        binding.details.physicalExaminations.tvDescription.text = "Respiratory system, inconsistent breathing\n" +
                "Suspendisse in lorem diam. Donec est ex, convallis eget est vel, commodo eleifend erat."
        binding.details.labTestReferred.tvDescription.text = "Glucose tolerance,\n" +
                "Ultrasound."
        binding.details.prescribedMedicine.tvDescription.text = "Glibenclamide, Oral - 10 mg / TDS / 30 days / After Breakfast, Lunch and Dinner\n" +
                "Morphine, Oral         - 50 mg / PRN / 5 days / After Breakfast"
        binding.cvdRisk.tvDescription.setTextColor(ContextCompat.getColor(requireContext(), R.color.high_risk_color))
        binding.diagnoses.tvDescription.setTextColor(ContextCompat.getColor(requireContext(), R.color.navy_blue))
        binding.diagnoses.tvDescription.typeface = ResourcesCompat.getFont(requireContext(), R.font.inter_bold)
    }
}