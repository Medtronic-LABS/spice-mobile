package com.medtroniclabs.spice.ui.medicalreview.fragment

import android.graphics.Point
import android.os.Bundle
import android.view.*
import android.widget.EditText
import androidx.core.widget.NestedScrollView
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.markMandatory
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.PatientDetailsModel
import com.medtroniclabs.spice.databinding.FragmentFirstMedicalReviewBinding
import com.medtroniclabs.spice.db.tables.ComplaintsEntity
import com.medtroniclabs.spice.db.tables.PhysicalExaminationEntity
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.TagListCustomView
import com.medtroniclabs.spice.ui.medicalreview.MedicalReviewBaseActivity
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.MedicalReviewBaseViewModel
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel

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
                getString(R.string.next), getString(R.string.finish_review)
            )
        }
    }

    private fun EditText.touchObserver() {
        setOnTouchListener { view, event ->
            view.parent.requestDisallowInterceptTouchEvent(true)
            if ((event.action and MotionEvent.ACTION_MASK) == MotionEvent.ACTION_SCROLL) {
                view.parent.requestDisallowInterceptTouchEvent(false)
            } else {
                performClick()
            }
            return@setOnTouchListener false
        }
    }

    private fun attachObserver() {
        viewModel.physicalExaminationResponse.observe(viewLifecycleOwner) { list ->
            list?.let { examinations ->
                physicalExaminationTagListCustomView.addChipItemList(
                    examinations,
                    viewModel.physicalExamsList
                )
            }
        }

        viewModel.chiefCompliants.observe(viewLifecycleOwner) { list ->
            list?.let { complaints ->
                chiefComplaintsTagListCustomView.addChipItemList(
                    complaints,
                    viewModel.complaintsList
                )
            }
        }

        viewModel.validateValues.observe(viewLifecycleOwner) { statusCode ->
            if (statusCode == 2) {
                if (!binding.etClinicalNotes.text?.trim().isNullOrEmpty()) {
                    binding.tvClinicalNoteErrorMessage.visibility = View.GONE
                    if(viewModel.medicalReviewEditModel.patient_track_id.isNullOrBlank()) {
                        (context as BaseActivity).showAlertWith(getString(R.string.pull_down_refresh_message),  getString(R.string.refresh),false) {
                            if (activity is MedicalReviewBaseActivity) {
                                (activity as MedicalReviewBaseActivity).swipeRefresh(true)
                            }
                        }
                    } else {
                        viewModel.validateFlg.value = 0
                        viewModel.medicalReviewEditModel?.continuous_medical_review =
                            viewModel.continuousMedicalRequest
                        (activity as MedicalReviewBaseActivity).showHideContainer()
                    }
                } else {
                    viewModel.validateFlg.value = 1
                    binding.tvClinicalNoteErrorMessage.visibility = View.VISIBLE
                    binding.tvClinicalNoteErrorMessage.text =
                        getString(R.string.please_check_your_inputs)
                    if (activity is MedicalReviewBaseActivity) {
                        val baseActivity =  (activity as MedicalReviewBaseActivity)
                        val scrollView = baseActivity.getScrollview()
                        scrollToView(scrollView, binding.cardClinicalNote)
                    }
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

    /**
     * Used to scroll to the given view.
     *
     * @param scrollViewParent Parent ScrollView
     * @param view View to which we need to scroll.
     */
    private fun scrollToView(scrollViewParent: NestedScrollView, view: View) {
        // Get deepChild Offset
        val childOffset = Point()
        getDeepChildOffset(scrollViewParent, view.parent, view, childOffset)
        // Scroll to child.
        scrollViewParent.smoothScrollTo(0, childOffset.y)
    }

    /**
     * Used to get deep child offset.
     *
     *
     * 1. We need to scroll to child in scrollview, but the child may not the direct child to scrollview.
     * 2. So to get correct child position to scroll, we need to iterate through all of its parent views till the main parent.
     *
     * @param mainParent        Main Top parent.
     * @param parent            Parent.
     * @param child             Child.
     * @param accumulatedOffset Accumulated Offset.
     */
    private fun getDeepChildOffset(
        mainParent: ViewGroup,
        parent: ViewParent,
        child: View,
        accumulatedOffset: Point
    ) {
        val parentGroup = parent as ViewGroup
        accumulatedOffset.x += child.left
        accumulatedOffset.y += child.top
        if (parentGroup == mainParent) {
            return
        }
        getDeepChildOffset(mainParent, parentGroup.parent, parentGroup, accumulatedOffset)
    }

    private fun loadPatientInformation(data: PatientDetailsModel?) {
        data?.apply {
            viewModel.medicalReviewEditModel.patient_track_id = _id
            SecuredPreference.getSelectedSiteEntity()?.apply {
                viewModel.medicalReviewEditModel.tenant_id = tenantId
            }
            patientViewModel.patientVisitId?.let {
                viewModel.medicalReviewEditModel.patient_visit_id = it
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
        binding.etChiefComplaintsComments.touchObserver()
        binding.etClinicalNotes.touchObserver()
        binding.etPhysicalExaminationComments.touchObserver()
    }

    private fun setSelectedPhysicalExamination() {
        val selectedTag = physicalExaminationTagListCustomView.getSelectedTags()
        val list: ArrayList<String> = ArrayList()
        val selecedExams: ArrayList<String> = ArrayList()
        selectedTag.forEach {
            if (it is PhysicalExaminationEntity) {
                list.add(it._id)
                selecedExams.add(it.name)
            }
        }
        viewModel.physicalExamsList = selecedExams
        viewModel.continuousMedicalRequest.physical_exams = list
    }

    private fun setSelectedComplaint() {
        val selectedTag = chiefComplaintsTagListCustomView.getSelectedTags()
        val list: ArrayList<String> = ArrayList()
        val selecedName: ArrayList<String> = ArrayList()
        selectedTag.forEach {
            if (it is ComplaintsEntity) {
                list.add(it._id)
                selecedName.add(it.name)
            }
        }
        viewModel.complaintsList = selecedName
        viewModel.continuousMedicalRequest.complaints = list
    }

    private fun getDataList() {
        viewModel.getPhysicalExaminationEntity()
        viewModel.getComplaints()
        prefillComments()

        binding.etChiefComplaintsComments.addTextChangedListener { chiefComplaints ->
            if (chiefComplaints.isNullOrBlank()) {
                viewModel.continuousMedicalRequest.complaint_comments = null
            } else {
                if (chiefComplaints.isBlank()){
                    viewModel.continuousMedicalRequest.complaint_comments = null
                }else{
                    viewModel.continuousMedicalRequest.complaint_comments = chiefComplaints.trim().toString()
                }
            }
        }

        binding.etClinicalNotes.addTextChangedListener { clinicalNotes ->
            if (clinicalNotes.isNullOrBlank()) {
                viewModel.continuousMedicalRequest.clinical_note = null
            } else {
                if (clinicalNotes.isBlank()){
                    viewModel.continuousMedicalRequest.clinical_note = null
                }else{
                    viewModel.continuousMedicalRequest.clinical_note = clinicalNotes.trim().toString()
                }
            }
        }

        binding.etPhysicalExaminationComments.addTextChangedListener { physicalExamination ->
            if (physicalExamination.isNullOrBlank()) {
                viewModel.continuousMedicalRequest.physical_exam_comments = null
            } else {
                if (physicalExamination.isBlank()){
                    viewModel.continuousMedicalRequest.physical_exam_comments = null
                }else {
                    viewModel.continuousMedicalRequest.physical_exam_comments = physicalExamination.trim().toString()
                }
            }
        }
    }

    private fun prefillComments() {
        viewModel.continuousMedicalRequest.complaint_comments?.let { complaints ->
            binding.etChiefComplaintsComments.setText(complaints)
        }
        viewModel.continuousMedicalRequest.clinical_note?.let { note ->
            binding.etClinicalNotes.setText(note)
        }
        viewModel.continuousMedicalRequest.physical_exam_comments?.let { physicalExam ->
            binding.etPhysicalExaminationComments.setText(physicalExam)
        }
    }

    companion object
    {
        const val TAG = "FirstContinuousMedicalReviewFragment"
    }

}