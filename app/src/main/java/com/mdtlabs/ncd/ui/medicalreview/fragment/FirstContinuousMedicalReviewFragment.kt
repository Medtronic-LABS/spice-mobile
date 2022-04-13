package com.mdtlabs.ncd.ui.medicalreview.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.PatientDetailsModel
import com.mdtlabs.ncd.databinding.FragmentFirstMedicalReviewBinding
import com.mdtlabs.ncd.db.tables.ComplaintsEntity
import com.mdtlabs.ncd.db.tables.PhysicalExaminationEntity
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.TagListCustomView
import com.mdtlabs.ncd.ui.medicalreview.MedicalReviewBaseActivity
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.MedicalReviewBaseViewModel
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel

class FirstContinuousMedicalReviewFragment : Fragment() {

    lateinit var binding: FragmentFirstMedicalReviewBinding

    private val viewModel: MedicalReviewBaseViewModel by activityViewModels()
    private val patientViewModel: PatientDetailViewModel by activityViewModels()

    private lateinit var chiefComplaintsTagListCustomView: TagListCustomView
    private lateinit var physicalExaminationTagListCustomView: TagListCustomView

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentFirstMedicalReviewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeView()
        getDataList()
        attachObserver()
        if (requireActivity() is MedicalReviewBaseActivity) {
            (requireActivity() as MedicalReviewBaseActivity).changeButtonTextToFinishMedicalReview(
                getString(
                    R.string.finish_review
                )
            )
        }
    }

    private fun attachObserver() {
        viewModel.physicalExaminationResponse.observe(viewLifecycleOwner) { list ->
            list?.let {
                physicalExaminationTagListCustomView.addChipItemList(it)
            }
        }

        viewModel.chiefCompliants.observe(viewLifecycleOwner) { list ->
            list?.let {
                chiefComplaintsTagListCustomView.addChipItemList(it)
            }
        }

        viewModel.validateValues.observe(viewLifecycleOwner) { statusCode ->
            if (statusCode == 2) {
                if (viewModel.continuousMedicalRequest.clinical_note != null) {
                    binding.tvClinicalNoteErrorMessage.visibility = View.GONE
                    viewModel.createContinuousMedicalReview(viewModel.continuousMedicalRequest)
                } else {
                    binding.tvClinicalNoteErrorMessage.visibility = View.VISIBLE
                    binding.tvClinicalNoteErrorMessage.text =
                        getString(R.string.please_check_your_inputs)
                }
            }
        }

        patientViewModel.patientDetailsResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {

                }
                ResourceState.ERROR -> {

                }
                ResourceState.SUCCESS -> {
                    loadPatientInformation(resourceState.data)
                }
            }
        }
    }

    private fun loadPatientInformation(data: PatientDetailsModel?) {
        data?.apply {
            viewModel.continuousMedicalRequest.patient_track_id = _id
            SecuredPreference.getSelectedSiteEntity()?.apply {
                viewModel.continuousMedicalRequest.tenant_id = tenantId
            }
            patientViewModel.patientVisitId?.let {
                viewModel.continuousMedicalRequest.patient_visit_id = it
            }
        }
    }

    private fun initializeView() {
        chiefComplaintsTagListCustomView =
            TagListCustomView(requireContext(), binding.tagviewChiefComplaints) { isEmpty ->
                setSelectedComplaint()
            }
        physicalExaminationTagListCustomView =
            TagListCustomView(requireContext(), binding.tagPhysicalExamination) { isEmpty ->
                setSelectedPhysicalExamination()
            }
        binding.tvClinicalNotesTitle.markMandatory()
    }

    private fun setSelectedPhysicalExamination() {
        val selectedTag = physicalExaminationTagListCustomView.getSelectedTags()
        val list: ArrayList<String> = ArrayList()
        selectedTag.forEach {
            if (it is PhysicalExaminationEntity) {
                list.add(it._id)
            }
        }
        viewModel.continuousMedicalRequest.physical_exams = list
    }

    private fun setSelectedComplaint() {
        val selectedTag = chiefComplaintsTagListCustomView.getSelectedTags()
        val list: ArrayList<String> = ArrayList()
        selectedTag.forEach {
            if (it is ComplaintsEntity) {
                list.add(it._id)
            }
        }
        viewModel.continuousMedicalRequest.complaints = list
    }

    private fun getDataList() {
        viewModel.getPhysicalExaminationEntity()
        viewModel.getComplaints()

        binding.etChiefComplaintsComments.addTextChangedListener { chiefComplaints ->
            if (chiefComplaints.isNullOrEmpty()) {
                viewModel.continuousMedicalRequest.complaint_comments = null
            } else {
                viewModel.continuousMedicalRequest.complaint_comments = chiefComplaints.toString()
            }
        }

        binding.etClinicalNotes.addTextChangedListener { clinicalNotes ->
            if (clinicalNotes.isNullOrEmpty()) {
                viewModel.continuousMedicalRequest.clinical_note = null
            } else {
                viewModel.continuousMedicalRequest.clinical_note = clinicalNotes.toString()
            }
        }

        binding.etPhysicalExaminationComments.addTextChangedListener { physicalExamination ->
            if (physicalExamination.isNullOrEmpty()) {
                viewModel.continuousMedicalRequest.physical_exam_comments = null
            } else {
                viewModel.continuousMedicalRequest.physical_exam_comments =
                    physicalExamination.toString()
            }
        }
    }

    companion object
    {
        const val TAG = "FirstContinuousMedicalReviewFragment"
    }

}