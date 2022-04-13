package com.mdtlabs.ncd.ui.medicalreview

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.PopupWindow
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.*
import com.mdtlabs.ncd.databinding.FragmentMedicalReviewHistoryBinding
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.MedicalReviewPatientHistoryViewModel
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel

class MedicalReviewHistoryFragment : Fragment(), View.OnClickListener, DateSelectionListener {
    private lateinit var binding: FragmentMedicalReviewHistoryBinding
    private val patientViewModel: PatientDetailViewModel by activityViewModels()
    val viewModel: MedicalReviewPatientHistoryViewModel by activityViewModels()
    var listPopupWindow: PopupWindow? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentMedicalReviewHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setListeners()
        attachObserver()
    }

    private fun attachObserver() {
        patientViewModel.patientDetailsResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    binding.CenterProgress.visibility = View.VISIBLE
                }
                ResourceState.SUCCESS -> {
                    getMedicalReviewHistory(resourceState.data)
                }
                ResourceState.ERROR -> {
                    binding.CenterProgress.visibility = View.GONE
                }
            }
        }
        viewModel.patientMedicalHistoryListResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    binding.cardMedicalReviewHistory.visibility = View.GONE
                    binding.CenterProgress.visibility = View.VISIBLE
                    binding.ivRefresh.visibility = View.GONE
                }
                ResourceState.SUCCESS -> {
                    binding.cardMedicalReviewHistory.visibility = View.VISIBLE
                    binding.ivRefresh.visibility = View.GONE
                    binding.CenterProgress.visibility = View.GONE
                    loadReviewData(resourceState.data, true)
                }
                ResourceState.ERROR -> {
                    binding.cardMedicalReviewHistory.visibility = View.GONE
                    binding.CenterProgress.visibility = View.GONE
                    binding.ivRefresh.visibility = View.VISIBLE
                }
            }
        }
        viewModel.patientMedicalHistoryListResponseByID.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    binding.cardMedicalReviewHistory.visibility = View.GONE
                    binding.CenterProgress.visibility = View.VISIBLE
                    binding.ivRefresh.visibility = View.GONE
                }
                ResourceState.SUCCESS -> {
                    binding.cardMedicalReviewHistory.visibility = View.VISIBLE
                    binding.CenterProgress.visibility = View.GONE
                    binding.ivRefresh.visibility = View.GONE
                    loadReviewData(resourceState.data, false)
                }
                ResourceState.ERROR -> {
                    binding.ivRefresh.visibility = View.VISIBLE
                    binding.cardMedicalReviewHistory.visibility = View.GONE
                    binding.CenterProgress.visibility = View.GONE
                }
            }
        }
    }

    private fun loadReviewData(data: PatientMedicalReviewHistoryResponse?, updateDate: Boolean) {
        data?.apply {
            if (data.patientMedicalReview.isNotEmpty()) {
                binding.tvEmptyInformation.visibility = View.GONE
                binding.tvDate.text = DateUtils.convertDateTimeToDate(
                    data.patientMedicalReview[data.patientMedicalReview.size - 1].reviewed_at,
                    DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                    DateUtils.DATE_FORMAT_ddMMMyyyy
                )
                binding.tvComplaints.text = getComplaints(data.patientMedicalReview)
                binding.tvExaminations.text = getExaminations(data.patientMedicalReview)
                binding.tvNotes.text = getNotes(data.patientMedicalReview)
                viewModel.SelectedPatientMedicalReviewId =
                    patientMedicalReview[data.patientMedicalReview.size - 1].patient_visit_id
                binding.ivPrevious.isEnabled = checkForPreviousItem() != -1
                binding.ivNext.isEnabled = checkNextItem() != -1
                if (updateDate) {
                    loadDatesMenu(patient_review_dates)
                } else {
                    val view =
                        listPopupWindow?.contentView?.findViewById<RecyclerView>(R.id.rvDateList)
                    if (view != null && view.adapter is DateListAdapter) {
                        viewModel.patientMedicalHistoryListResponse.value?.data?.let {
                            view.adapter = DateListAdapter(
                                it.patient_review_dates,
                                viewModel.SelectedPatientMedicalReviewId,
                                this@MedicalReviewHistoryFragment
                            )
                        }
                    }
                }

            } else {
                binding.tvEmptyInformation.visibility = View.VISIBLE
                binding.cardMedicalReviewHistory.visibility = View.GONE
            }
        } ?: kotlin.run {
            binding.tvEmptyInformation.visibility = View.VISIBLE
            binding.cardMedicalReviewHistory.visibility = View.GONE
        }
    }

    private fun getNotes(patientMedicalReview: ArrayList<PatientMedicalReviewModel>): String {
        val resultStringBuilder = StringBuilder()
        if(patientMedicalReview.isNotEmpty()){
            patientMedicalReview.forEachIndexed { count, list ->
                if (list.clinical_note.isNotEmpty()) {
                    resultStringBuilder.append(list.clinical_note)
                }
                if (count != patientMedicalReview.size - 1 && patientMedicalReview.get(count+1).clinical_note.isNotEmpty()) {
                    resultStringBuilder.append(getString(R.string.comma_symbol))
                }
            }
        }
        return resultStringBuilder.toString().ifEmpty { getString(R.string.hypen_symbol) }
    }

    private fun getExaminations(patientMedicalReview: ArrayList<PatientMedicalReviewModel>): String {
        val resultStringBuilder = StringBuilder()
        if (patientMedicalReview.isNotEmpty()) {
            patientMedicalReview.forEachIndexed { count, list ->
                if (list.physical_exams.isNotEmpty()) {
                    list.physical_exams.forEachIndexed { index, generalModel ->
                        resultStringBuilder.append(generalModel.name)
                        if (index != list.physical_exams.size - 1) {
                            resultStringBuilder.append(getString(R.string.comma_symbol))
                        }
                    }
                }
                if (count != patientMedicalReview.size - 1 && patientMedicalReview.get(count + 1).physical_exams.isNotEmpty()) {
                    resultStringBuilder.append(getString(R.string.comma_symbol))
                }
            }
        }
        return resultStringBuilder.toString().ifEmpty { getString(R.string.hypen_symbol) }
    }

    private fun getComplaints(patientMedicalReview: java.util.ArrayList<PatientMedicalReviewModel>): String {
        val resultStringBuilder = StringBuilder()
        if (patientMedicalReview.isNotEmpty()) {
            patientMedicalReview.forEachIndexed { count, list ->
                if (list.complaints.isNotEmpty()) {
                    list.complaints.forEachIndexed { index, generalModel ->
                        resultStringBuilder.append(generalModel.name)
                        if (index != list.complaints.size - 1) {
                            resultStringBuilder.append(getString(R.string.comma_symbol))
                        }
                    }
                }
                if (count != patientMedicalReview.size - 1 && patientMedicalReview.get(count + 1).complaints.isNotEmpty()) {
                    resultStringBuilder.append(getString(R.string.comma_symbol))
                }
            }
        }
        return resultStringBuilder.toString().ifEmpty { getString(R.string.hypen_symbol) }
    }

    private fun getMedicalReviewHistory(data: PatientDetailsModel?) {
        data?.let { patient ->
            SecuredPreference.getSelectedSiteEntity()?.let {
                val request = PatientHistoryRequest(true, patient._id, it.tenantId)
                viewModel.getPatientMedicalHistory(request)
            }
        }
    }

    private fun setListeners() {
        binding.ivChoose.setOnClickListener(this)
        binding.ivNext.setOnClickListener(this)
        binding.ivPrevious.setOnClickListener(this)
        binding.ivRefresh.setOnClickListener(this)
    }


    override fun onClick(mView: View?) {
        when (mView) {
            binding.ivChoose -> {
                listPopupWindow?.isOutsideTouchable = true
                listPopupWindow?.isFocusable = true
                listPopupWindow?.showAsDropDown(binding.ivChoose)
            }
            binding.ivNext -> {
                getNextItemToCurrent()
            }
            binding.ivPrevious -> {
                getPreviousItemToCurrent()
            }
            binding.ivRefresh -> {
                patientViewModel.patientDetailsResponse.value?.data?.let { patient ->
                    SecuredPreference.getSelectedSiteEntity()?.let {
                        if (viewModel.SelectedPatientMedicalReviewId == null) {
                            val request = PatientHistoryRequest(true, patient._id, it.tenantId)
                            viewModel.getPatientMedicalHistory(request)
                        } else {
                            val request = PatientHistoryRequest(
                                false,
                                patient._id,
                                it.tenantId,
                                patient_visit_id = viewModel.SelectedPatientMedicalReviewId
                            )
                            viewModel.getPatientMedicalHistoryByID(request)
                        }
                    }
                }
            }
        }
    }

    private fun loadDatesMenu(dates: ArrayList<VisitDateModel>) {
        val inflater =
            requireActivity().getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        val view = inflater.inflate(R.layout.layout_popup_window, null)
        val recyclerView = view.findViewById<RecyclerView>(R.id.rvDateList)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.addItemDecoration(
            DividerItemDecoration(
                recyclerView.context,
                DividerItemDecoration.VERTICAL
            )
        )
        val adapter = DateListAdapter(dates, viewModel.SelectedPatientMedicalReviewId, this)
        recyclerView.adapter = adapter
        listPopupWindow = PopupWindow(
            view,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onDateSelected(_id: String) {
        SecuredPreference.getSelectedSiteEntity()?.let { site ->
            patientViewModel.patientDetailsResponse.value?.data?.let { patientInfo ->
                val request = PatientHistoryRequest(
                    false,
                    patientInfo._id,
                    site.tenantId,
                    patient_visit_id = _id
                )
                viewModel.getPatientMedicalHistoryByID(request)
            }
        }
        listPopupWindow?.dismiss()
    }

    private fun getPreviousItemToCurrent() {
        val selectedIndex = checkForPreviousItem()
        viewModel.patientMedicalHistoryListResponse.value?.data?.apply {
            if (selectedIndex != -1) {
                SecuredPreference.getSelectedSiteEntity()?.let { site ->
                    patientViewModel.patientDetailsResponse.value?.data?.let { patientInfo ->
                        val request = PatientHistoryRequest(
                            false,
                            patientInfo._id,
                            site.tenantId,
                            patient_visit_id = patient_review_dates[selectedIndex]._id
                        )
                        viewModel.getPatientMedicalHistoryByID(request)
                    }
                }
            }
        }
    }

    private fun checkForPreviousItem(): Int {
        var selectedIndex = -1
        viewModel.patientMedicalHistoryListResponse.value?.data?.apply {
            patient_review_dates.forEachIndexed { index, dateModel ->
                if (dateModel._id == viewModel.SelectedPatientMedicalReviewId) {
                    selectedIndex = index - 1
                }
            }
        }
        return selectedIndex
    }

    private fun checkNextItem(): Int {
        var selectedIndex = -1
        viewModel.patientMedicalHistoryListResponse.value?.data?.apply {
            patient_review_dates.forEachIndexed { index, dateModel ->
                if (dateModel._id == viewModel.SelectedPatientMedicalReviewId) {
                    if (index + 1 < patient_review_dates.size) {
                        selectedIndex = index + 1
                    }
                }
            }
        }
        return selectedIndex
    }

    private fun getNextItemToCurrent() {
        val selectedIndex = checkNextItem()
        viewModel.patientMedicalHistoryListResponse.value?.data?.apply {
            if (selectedIndex != -1) {
                SecuredPreference.getSelectedSiteEntity()?.let { site ->
                    patientViewModel.patientDetailsResponse.value?.data?.let { patientInfo ->
                        val request = PatientHistoryRequest(
                            false,
                            patientInfo._id,
                            site.tenantId,
                            patient_visit_id = patient_review_dates[selectedIndex]._id
                        )
                        viewModel.getPatientMedicalHistoryByID(request)
                    }
                }
            }
        }
    }
}