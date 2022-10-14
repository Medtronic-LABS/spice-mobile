package com.medtroniclabs.spice.ui.medicalreview

import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import android.text.Editable
import android.text.SpannableString
import android.text.TextWatcher
import android.text.style.UnderlineSpan
import android.view.View
import android.widget.AdapterView
import android.widget.TextView
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.analytics.FirebaseEventConstants
import com.medtroniclabs.spice.appextensions.hideKeyboard
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.CustomSpinnerAdapter
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.common.MedicalReviewConstant
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.MedicationSearchReqModel
import com.medtroniclabs.spice.data.model.PatientPrescriptionModel
import com.medtroniclabs.spice.data.model.PrescriptionModel
import com.medtroniclabs.spice.databinding.ActivityPrescriptionCopyBinding
import com.medtroniclabs.spice.databinding.LayoutMedicationEditBinding
import com.medtroniclabs.spice.databinding.LayoutMedicationViewBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.medicalreview.adapter.PrescriptionAdapter
import com.medtroniclabs.spice.ui.medicalreview.dialog.InstructionExpansionDialog
import com.medtroniclabs.spice.ui.medicalreview.dialog.MedicationHistoryDialogFragment
import com.medtroniclabs.spice.ui.medicalreview.dialog.SignatureDialogFragment
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PrescriptionCopyViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PrescriptionCopyActivity : BaseActivity(), View.OnClickListener, SignatureListener,
    MedicationListener {

    private lateinit var binding: ActivityPrescriptionCopyBinding

    private val prescriptionViewModel: PrescriptionCopyViewModel by viewModels()

    private val viewModel: PatientDetailViewModel by viewModels()

    private lateinit var prescriptionAdapter: PrescriptionAdapter
    private var canSearch: Boolean = true

    private var isFromSummaryPage = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPrescriptionCopyBinding.inflate(layoutInflater)
        setMainContentView(binding.root, isToolbarVisible = true, getString(R.string.prescription))
        getIntentValues()
        initializeView()
        attachObserver()
        clickListener()
    }

    private fun getIntentValues() {
        prescriptionViewModel.patient_track_id =
            intent.getStringExtra(IntentConstants.IntentPatientID)
        prescriptionViewModel.patient_visit_id =
            intent.getStringExtra(IntentConstants.IntentVisitId)
        prescriptionViewModel.tenant_id = SecuredPreference.getSelectedSiteEntity()?.tenantId
        isFromSummaryPage = intent.getBooleanExtra(IntentConstants.isFromSummaryPage, false)
    }

    private fun clickListener() {
        binding.btnAddMedicine.safeClickListener(this)
        binding.btnPrescribe.safeClickListener(this)
        binding.tvDiscontinuedMedication.safeClickListener(this)
        binding.btnBack.safeClickListener(this)
        binding.btnRenewAll.safeClickListener(this)
    }

    private fun attachObserver() {
        viewModel.medicationSearchResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                }
                ResourceState.ERROR -> {
                }
                ResourceState.SUCCESS -> {
                    resourceState.data?.let {
                        generateSuggestions(it)
                    }
                }
            }
        }

        prescriptionViewModel.prescriptionListLiveDate.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let {
                        prescriptionViewModel.prescriptionUIModel = ArrayList()
                        prescriptionViewModel.prescriptionUIModel!!.addAll(it)
                    } ?: kotlin.run {
                        prescriptionViewModel.prescriptionUIModel = null
                    }
                    loadPrescriptionListData()
                }
            }
        }

        prescriptionViewModel.removePrescriptionLiveDate.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState?.message?.let { message ->
                        showErrorDialogue(getString(R.string.error),message, false, {})
                    }
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    binding.llDiscontinuedMedication.visibility = View.GONE
                    binding.tvDiscontinuedMedication.text =
                        getString(R.string.view_discontinued_medication)
                    prescriptionViewModel.getPrescriptionList(
                        false
                    )
                }
            }
        }
        prescriptionViewModel.updatePrescriptionLiveDate.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState?.message?.let { message ->
                        showErrorDialogue(getString(R.string.error),message, false, {})
                    }
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    if (isFromSummaryPage) {
                        setResult(Activity.RESULT_OK)
                    }
                    finish()
                }
            }
        }
        prescriptionViewModel.frequencyList.observe(this) {
            prescriptionViewModel.getDosageUnitList()
        }

        prescriptionViewModel.unitList.observe(this) {
            prescriptionViewModel.getPrescriptionList(
                false
            )
        }

        prescriptionViewModel.disContinuedPrescriptionListLiveDate.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    resourceState.data?.let {
                        if (it.size > 0) {
                            val discontinuedMedicationAdapter =
                                DiscontinuedMedicationAdapter(it, this)
                            binding.rvDiscontinuedMedicationList.layoutManager =
                                LinearLayoutManager(this)
                            binding.rvDiscontinuedMedicationList.adapter =
                                discontinuedMedicationAdapter
                            showDMRecyclerView()
                        } else {
                            hideDMRecyclerView()
                        }
                    } ?: kotlin.run {
                        binding.llDiscontinuedMedication.visibility = View.GONE
                    }
                    hideLoading()
                }
            }
        }

        prescriptionViewModel.medicationHistoryLiveData.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.patient_prescription?.let {
                        MedicationHistoryDialogFragment.newInstance(it)
                            .show(supportFragmentManager, MedicationHistoryDialogFragment.TAG)
                    }
                }
            }
        }

        prescriptionViewModel.reloadInstruction.observe(this) {
            if (it) {
                loadPrescriptionListData()
            }
        }
    }

    private fun showDMRecyclerView() {
        binding.apply {
            llDiscontinuedMedication.visibility = View.VISIBLE
            rvDiscontinuedMedicationList.visibility = View.VISIBLE
            tvDMNoData.visibility = View.GONE
            tvDiscontinuedMedication.text = getString(R.string.hide_discontinued_medication)
        }
    }

    private fun hideDMRecyclerView() {
        binding.apply {
            rvDiscontinuedMedicationList.visibility = View.GONE
            llDiscontinuedMedication.visibility = View.VISIBLE
            tvDMNoData.visibility = View.VISIBLE
            tvDiscontinuedMedication.text = getString(R.string.hide_discontinued_medication)
        }
    }


    private fun loadPrescriptionListData() {
        prescriptionViewModel.prescriptionUIModel?.let {
            if (it.size > 0) {
                showRecyclerView()
                loadPrescriptionData(it)
            } else {
                hideRecyclerView()
            }
        }

        changeButtonVisibility()
    }

    private fun loadPrescriptionData(data: ArrayList<PrescriptionModel>) {
        binding.llMedicationList.removeAllViews()
        data.forEachIndexed { index, model ->
            if (model.prescribed_since.isNullOrBlank() || model.isEdit) {
                if (index == data.size - 1) {
                    loadMedicationEdit(model, true, index)
                } else {
                    loadMedicationEdit(model, false, index)
                }
            } else {
                if (index == data.size - 1) {
                    loadMedicationView(model, true, index)
                } else {
                    loadMedicationView(model, false, index)
                }
            }
        }
    }

    private fun loadMedicationEdit(model: PrescriptionModel, dividerStatus: Boolean, index: Int) {
        val medicationEditBinding = LayoutMedicationEditBinding.inflate(layoutInflater)
        medicationEditBinding.tvMedicationName.text =
            if (model.medication_name.isNullOrBlank()) getString(R.string.separator_hyphen) else model.medication_name
        medicationEditBinding.etDosage.setText(model.enteredDosageUnitValue ?: "")
        if (model.dosage_form_name_entered.isNullOrBlank() || model.medication == "other") {
            medicationEditBinding.tvForm.visibility = View.GONE
            medicationEditBinding.spinnerForm.visibility = View.VISIBLE
            val spinnerFormAdapter = CustomSpinnerAdapter(this)
            spinnerFormAdapter.setData(getFormName())
            medicationEditBinding.spinnerForm.adapter = spinnerFormAdapter
            medicationEditBinding.spinnerForm.onItemSelectedListener =
                object : AdapterView.OnItemSelectedListener {
                    override fun onItemSelected(p0: AdapterView<*>?, p1: View?, p2: Int, p3: Long) {
                        val selectedItem = spinnerFormAdapter.getData(position = p2)
                        selectedItem?.let {
                            model.dosage_form_name_entered = it[DefinedParams.ID] as String
                        }
                    }

                    override fun onNothingSelected(p0: AdapterView<*>?) {

                    }
                }
            model.dosage_form_name_entered?.let {
                if (it != getString(R.string.please_select) && spinnerFormAdapter.getIndexOfItemByName(
                        it
                    ) != -1
                )
                    medicationEditBinding.spinnerForm.setSelection(
                        spinnerFormAdapter.getIndexOfItemByName(
                            it
                        ), true
                    )
            } ?: kotlin.run {
                medicationEditBinding.spinnerForm.setSelection(0, true)
            }
        } else {
            medicationEditBinding.tvForm.visibility = View.VISIBLE
            medicationEditBinding.spinnerForm.visibility = View.GONE
            medicationEditBinding.tvForm.text = model.dosage_form_name_entered
        }
        model.filledPrescriptionDays?.let {
            medicationEditBinding.etPrescribedDays.setText(it.toString())
        } ?: kotlin.run {
            medicationEditBinding.etPrescribedDays.setText("")
        }

        medicationEditBinding.tvMedicineErrorMessage.tag =
            "${model.datetime}${model.medication_name}"

        if (dividerStatus) {
            medicationEditBinding.divider.visibility = View.GONE
        } else {
            medicationEditBinding.divider.visibility = View.VISIBLE
        }
        medicationEditBinding.etInstruction.text = model.instruction_entered ?: ""
        val dosageAdapter = CustomSpinnerAdapter(this)
        dosageAdapter.setData(getDosageUnit())
        medicationEditBinding.tvUnit.adapter = dosageAdapter
        medicationEditBinding.tvUnit.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p0: AdapterView<*>?, p1: View?, p2: Int, p3: Long) {
                    val selectedItem = dosageAdapter.getData(position = p2)
                    selectedItem?.let {
                        model.dosage_unit_selected = it[DefinedParams.ID] as String
                        model.dosage_unit_name_entered = it[DefinedParams.NAME] as String
                    }
                }

                override fun onNothingSelected(p0: AdapterView<*>?) {

                }
            }
        model.dosage_unit_name_entered?.let {
            if (it != getString(R.string.please_select) && dosageAdapter.getIndexOfItemByName(it) != -1)
                medicationEditBinding.tvUnit.setSelection(dosageAdapter.getIndexOfItemByName(it), true)
        } ?: kotlin.run {
            medicationEditBinding.tvUnit.setSelection(0, true)
        }
        val adapter = CustomSpinnerAdapter(this)
        adapter.setData(getFrequencyList())
        medicationEditBinding.spinnerFrequency.adapter = adapter
        medicationEditBinding.spinnerFrequency.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p0: AdapterView<*>?, p1: View?, p2: Int, p3: Long) {
                    val selectedItem = adapter.getData(position = p2)
                    selectedItem?.let {
                        if (!(model.dosage_frequency_name_entered != null && model.dosage_frequency_name_entered!!.isNotEmpty() && model.dosage_frequency_name_entered == (it[DefinedParams.NAME] as String))) {
                            if (it.containsKey(DefinedParams.DESCRIPTION)) {
                                medicationEditBinding.etInstruction.text =
                                    it[DefinedParams.DESCRIPTION] as String
                            }
                        } else {
                            if (!model.instruction_entered.isNullOrBlank()) {
                                medicationEditBinding.etInstruction.text = model.instruction_entered
                            } else {
                                medicationEditBinding.etInstruction.text =
                                    it[DefinedParams.DESCRIPTION] as String
                            }
                        }
                        model.dosage_frequency_name_entered = it[DefinedParams.NAME] as String
                        model.dosage_frequency_entered = it[DefinedParams.ID] as String
                    }
                }

                override fun onNothingSelected(p0: AdapterView<*>?) {

                }
            }

        model.dosage_frequency_name_entered?.let {
            if (it != getString(R.string.please_select) && adapter.getIndexOfItemByName(it) != -1) {
                medicationEditBinding.spinnerFrequency.setSelection(adapter.getIndexOfItemByName(it), true)
            } else {
                medicationEditBinding.spinnerFrequency.setSelection(0, true)
            }
        } ?: kotlin.run {
            medicationEditBinding.spinnerFrequency.setSelection(0, true)
        }
        if (model.isEdit) {
            medicationEditBinding.ivResetMedication.visibility = View.VISIBLE
            medicationEditBinding.ivRemoveMedication.visibility = View.GONE
        } else {
            medicationEditBinding.ivResetMedication.visibility = View.GONE
            medicationEditBinding.ivRemoveMedication.visibility = View.VISIBLE
        }
        medicationEditBinding.etDosage.addTextChangedListener {
            if (it.isNullOrBlank()) {
                model.enteredDosageUnitValue = null
            } else {
                model.enteredDosageUnitValue = it.toString()
            }
        }
        medicationEditBinding.etPrescribedDays.addTextChangedListener {
            if (it.isNullOrBlank()) {
                model.filledPrescriptionDays = null
            } else {
                model.filledPrescriptionDays = it.toString().toIntOrNull()
            }
        }
        medicationEditBinding.etInstruction.addTextChangedListener {
            if (it == null) {
                model.instruction_entered = null
            } else {
                model.instruction_entered = it.toString()
            }
        }
        medicationEditBinding.ivRemoveMedication.safeClickListener {
            prescriptionViewModel.prescriptionUIModel?.remove(model)
            loadPrescriptionListData()
        }
        medicationEditBinding.ivResetMedication.safeClickListener {
            model.isEdit = false
            model.isEdited = false
            model.filledPrescriptionDays = model.prescribed_days
            model.enteredDosageUnitValue = model.dosage_unit_value
            model.dosage_form_name_entered = model.dosage_form_name
            model.dosage_frequency_name_entered = model.dosage_frequency_name
            model.dosage_frequency_entered = model.dosage_frequency
            model.dosage_unit_selected = model.dosage_unit
            model.dosage_unit_name_entered = model.dosage_unit_name
            model.instruction_entered = model.instruction_note
            loadPrescriptionListData()
        }
        medicationEditBinding.etInstruction.safeClickListener {
            InstructionExpansionDialog.newInstance(model)
                .show(supportFragmentManager, InstructionExpansionDialog.TAG)
        }
        binding.llMedicationList.addView(medicationEditBinding.root)
    }

    private fun getFormName(): ArrayList<Map<String, Any>> {
        val dropDownList = ArrayList<Map<String, Any>>()
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to MedicalReviewConstant.DefaultIDLabel,
                DefinedParams.ID to MedicalReviewConstant.DefaultID,
            )
        )
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.Tablet,
                DefinedParams.ID to DefinedParams.Tablet,
            )
        )
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.Liquid_Oral,
                DefinedParams.ID to DefinedParams.Liquid_Oral,
            )
        )
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.Injection_Injectable_Solution,
                DefinedParams.ID to DefinedParams.Injection_Injectable_Solution,
            )
        )
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.Capsule,
                DefinedParams.ID to DefinedParams.Capsule,
            )
        )

        return dropDownList
    }

    private fun getDosageUnit(): ArrayList<Map<String, Any>> {
        val dropDownList = ArrayList<Map<String, Any>>()
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to getString(R.string.please_select),
                DefinedParams.ID to "-1",
                DefinedParams.DESCRIPTION to ""
            )
        )
        prescriptionViewModel.unitList.value?.forEach {
            dropDownList.add(
                hashMapOf<String, Any>(
                    DefinedParams.NAME to it.unit,
                    DefinedParams.ID to it._id,
                )
            )
        }

        return dropDownList
    }

    private fun getFrequencyList(): ArrayList<Map<String, Any>> {
        val dropDownList = ArrayList<Map<String, Any>>()
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to getString(R.string.please_select),
                DefinedParams.ID to "-1",
                DefinedParams.DESCRIPTION to ""
            )
        )
        prescriptionViewModel.frequencyList.value?.forEach {
            dropDownList.add(
                hashMapOf<String, Any>(
                    DefinedParams.NAME to it.name,
                    DefinedParams.ID to it._id,
                    DefinedParams.DESCRIPTION to (it.description ?: "")
                )
            )
        }
        return dropDownList
    }

    private fun loadMedicationView(model: PrescriptionModel, dividerStatus: Boolean, index: Int) {
        val medicationBinding = LayoutMedicationViewBinding.inflate(layoutInflater)
        medicationBinding.tvMedicationName.text =
            if (model.medication_name.isNullOrBlank()) getString(R.string.separator_hyphen) else model.medication_name
        medicationBinding.tvDosage.text =
            if (model.dosage_unit_value.isNullOrBlank()) getString(R.string.separator_hyphen) else model.dosage_unit_value
        medicationBinding.tvUnit.text =
            if (model.dosage_unit_name.isNullOrBlank()) getString(R.string.separator_hyphen) else model.dosage_unit_name
        medicationBinding.tvForm.text =
            if (model.dosage_form_name.isNullOrBlank()) getString(R.string.separator_hyphen) else model.dosage_form_name
        medicationBinding.tvFrequency.text =
            if (model.dosage_frequency_name.isNullOrBlank()) getString(R.string.separator_hyphen) else model.dosage_frequency_name

        var prescribedDays = ""
        model.prescribed_days?.let {
            prescribedDays += it.toString()
        }
        val remainingDays = model.prescription_remaning_days ?: 0
        val daysLeft = if (remainingDays > 1) " Days Left" else " Day Left"
        val completed = "Completed"
        val resultedString: String
        if (remainingDays > 0) {
            resultedString = "$prescribedDays - $remainingDays$daysLeft"
            medicationBinding.tvPrescribedDays.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.black
                )
            )
            medicationBinding.ivPrescriptionCompleted.visibility = View.GONE
        } else {
            resultedString = "$prescribedDays - $completed"
            medicationBinding.tvPrescribedDays.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.medium_high_risk_color
                )
            )
            medicationBinding.ivPrescriptionCompleted.visibility = View.VISIBLE
        }
        if (dividerStatus) {
            medicationBinding.divider.visibility = View.GONE
        } else {
            medicationBinding.divider.visibility = View.VISIBLE
        }
        medicationBinding.tvPrescribedDays.text = resultedString

        medicationBinding.tvInformation.text =
            model.instruction_note ?: ""

        var strPrescribedSince = getString(R.string.separator_hyphen)
        model.prescribed_since?.let { prescribedSince ->
            strPrescribedSince = DateUtils.convertDateTimeToDate(
                prescribedSince,
                DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                DateUtils.DATE_FORMAT_ddMMMyyyy
            )
            medicationBinding.tvPrescribedSince.safeClickListener {
                model._id?.let { prescriptionID ->
                    prescriptionViewModel.getMedicationHistory(prescriptionID)
                }
            }
        } ?: kotlin.run {
            medicationBinding.tvPrescribedSince.text = getString(R.string.separator_hyphen)
        }
        val spannableString = SpannableString(strPrescribedSince)
        spannableString.setSpan(UnderlineSpan(), 0, strPrescribedSince.length, 0)
        medicationBinding.tvPrescribedSince.text = spannableString

        medicationBinding.ivEditMedication.safeClickListener {
            model.isEdit = true
            model.isEdited = true
            model.filledPrescriptionDays = null
            model.enteredDosageUnitValue = null
            model.dosage_form_name_entered = model.dosage_form_name
            model.dosage_unit_name_entered = null
            model.instruction_entered = null
            model.dosage_unit_selected = null
            model.dosage_frequency_entered = null
            model.dosage_frequency_name_entered = null
            loadPrescriptionListData()
        }

        medicationBinding.ivDeleteMedication.safeClickListener {
            showAlertDialogWithComments(
                getString(R.string.confirmation), message = getString(R.string.delete_confirmation),
                getString(R.string.ok),
                true) { isPositiveResult, discontinuedReason ->
                if (isPositiveResult) {
                    model._id?.let {
                        prescriptionViewModel.removePrescription(it, discontinuedReason)
                    }
                }
            }
        }

        binding.llMedicationList.addView(medicationBinding.root)
    }

    private fun changeButtonVisibility() {
        if(prescriptionViewModel.prescriptionUIModel != null && prescriptionViewModel.prescriptionUIModel!!.size > 0) {
            val data = prescriptionViewModel.prescriptionUIModel?.firstOrNull { !it._id.isNullOrBlank() && !it.isEdit}
            binding.btnRenewAll.visibility = if(data == null) View.GONE else View.VISIBLE
        }
        else
            binding.btnRenewAll.visibility = View.GONE

    }

    private fun hideRecyclerView() {
        binding.apply {
            btnPrescribe.isEnabled = false
            llMedicationList.visibility = View.GONE
            tvNoData.visibility = View.VISIBLE
        }
    }

    private fun showRecyclerView() {
        binding.apply {
            btnPrescribe.isEnabled = true
            llMedicationList.visibility = View.VISIBLE
            tvNoData.visibility = View.GONE
        }
    }

    private fun generateSuggestions(searchResultList: ArrayList<PrescriptionModel>) {
        val searchResults = ArrayList<Pair<String, String>>()
        if (searchResultList.isNotEmpty()) {
            searchResultList.forEach {
                val search = "${it.medication_name}, ${it.brand_name}, ${it.dosage_form_name}"
                if (isValidSuggestion(search)) searchResults.add(
                    Pair(
                        search,
                        it.classification_name ?: ""
                    )
                )
            }
        }
        prescriptionAdapter.setData(searchResults)
        binding.etPrescriptionSearch.setAdapter(prescriptionAdapter)
        if (searchResults.size > 0 && canSearch)
            binding.etPrescriptionSearch.showDropDown()
    }

    private fun isValidSuggestion(search: String): Boolean {
        val searchStr = search.replace(", ", "", true)
        return searchStr.isNotEmpty()
    }

    private fun initializeView() {
        prescriptionAdapter = PrescriptionAdapter(this)
        binding.etPrescriptionSearch.apply {
            setOnItemClickListener { _, _, position, _ ->
                canSearch = false
                hideKeyboard(this)
                viewModel.selectedMedication = null
                viewModel.medicationSearchResponse.value?.data?.let {
                    if (it.size > 0) {
                        viewModel.selectedMedication = it[position]

                        val search = getSearchString()
                        binding.etPrescriptionSearch.setText(search)
                        binding.etPrescriptionSearch.setSelection(search.length)
                    }
                }
            }
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {

                }

                override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {
                }

                override fun afterTextChanged(p0: Editable?) {
                    binding.btnAddMedicine.isEnabled =
                        !binding.etPrescriptionSearch.text.isNullOrBlank()
                    if (canSearch) {
                        text?.toString()?.let {
                            if (it.isNotEmpty() && it.length > 1) {
                                viewModel.searchMedication(MedicationSearchReqModel(it))
                            }
                        }
                    } else
                        canSearch = true
                }

            })
        }
        prescriptionViewModel.getFrequencyList()
    }

    private fun getSearchString(): String {
        var str = ""
        viewModel.selectedMedication?.let {
            val medicationName = it.medication_name ?: ""
            val brandName = it.brand_name ?: ""
            val dosageName = it.dosage_form_name ?: ""
            str = "$medicationName, $brandName, $dosageName"
        }
        return str
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnAddMedicine -> {
                binding.btnAddMedicine.isEnabled = false
                val prescription = binding.etPrescriptionSearch.text
                binding.etPrescriptionSearch.setText("")
                viewModel.selectedMedication?.let {
                    if (prescriptionViewModel.prescriptionUIModel == null) {
                        prescriptionViewModel.prescriptionUIModel = ArrayList()
                        val model = PrescriptionModel(
                            is_deleted = false,
                            medication = it._id,
                            dosage_frequency = it.dosage_frequency,
                            prescribed_days = it.prescribed_days,
                            medication_name = it.medication_name,
                            dosage_unit_value = it.dosage_unit_value,
                            dosage_unit_name = it.dosage_unit_name,
                            dosage_frequency_name = it.dosage_frequency_name,
                            instruction_note = it.instruction_note,
                            dosage_form_name = it.dosage_form_name,
                            dosage_form = it.dosage_form,
                            classification_name = it.classification_name,
                            brand_name = it.brand_name,

                            )
                        model.dosage_form_name_entered = it.dosage_form_name
                        prescriptionViewModel.prescriptionUIModel!!.add(
                            model
                        )
                        viewModel.selectedMedication = null
                    } else {
                        val model = PrescriptionModel(
                            is_deleted = false,
                            medication = it._id,
                            dosage_frequency = it.dosage_frequency,
                            prescribed_days = it.prescribed_days,
                            medication_name = it.medication_name,
                            dosage_unit_value = it.dosage_unit_value,
                            dosage_unit_name = it.dosage_unit_name,
                            dosage_frequency_name = it.dosage_frequency_name,
                            instruction_note = it.instruction_note,
                            dosage_form_name = it.dosage_form_name,
                            dosage_form = it.dosage_form,
                            classification_name = it.classification_name,
                            brand_name = it.brand_name
                        )
                        model.dosage_form_name_entered = it.dosage_form_name
                        prescriptionViewModel.prescriptionUIModel!!.add(
                            model
                        )
                        viewModel.selectedMedication = null
                    }
                    loadPrescriptionListData()
                } ?: kotlin.run {
                    if (!prescription.isNullOrBlank()) {
                        if (prescriptionViewModel.prescriptionUIModel == null) {
                            prescriptionViewModel.prescriptionUIModel = ArrayList()
                            prescriptionViewModel.prescriptionUIModel!!.add(
                                PrescriptionModel(
                                    is_deleted = false,
                                    medication = "other",
                                    dosage_frequency = null,
                                    prescribed_days = null,
                                    medication_name = prescription.toString(),
                                    dosage_unit_value = null,
                                    dosage_unit_name = null,
                                    dosage_frequency_name = null,
                                    instruction_note = null,
                                    dosage_form_name = null,
                                    dosage_form = null
                                )
                            )
                        } else {
                            prescriptionViewModel.prescriptionUIModel!!.add(
                                PrescriptionModel(
                                    is_deleted = false,
                                    medication = "other",
                                    dosage_frequency = null,
                                    prescribed_days = null,
                                    medication_name = prescription.toString(),
                                    dosage_unit_value = null,
                                    dosage_unit_name = null,
                                    dosage_frequency_name = null,
                                    instruction_note = null,
                                    dosage_form_name = null,
                                    dosage_form = null
                                )
                            )
                        }
                        loadPrescriptionListData()
                    }
                }
            }
            R.id.btnPrescribe -> {
                logFirebaseEvent(FirebaseEventConstants.mr_presc_prescribe)
                createOrUpdatePrescription()
            }
            R.id.tvDiscontinuedMedication -> {
                if (binding.llDiscontinuedMedication.visibility == View.GONE)
                {
                    logFirebaseEvent(FirebaseEventConstants.mr_presc_discontinued_medication)
                    prescriptionViewModel.getDiscountinuedPrescriptionList(true)
                }
                else {
                    binding.tvDiscontinuedMedication.text =
                        getString(R.string.view_discontinued_medication)
                    binding.llDiscontinuedMedication.visibility = View.GONE
                }
            }
            R.id.btnBack -> {
                logFirebaseEvent(FirebaseEventConstants.mr_presc_back_to_mr)
                finish()
            }
            R.id.btnRenewAll -> {
                logFirebaseEvent(FirebaseEventConstants.mr_presc_renew_all)
                changeAllToEditMode()
            }
        }
    }

    private fun changeAllToEditMode() {
        val list = prescriptionViewModel.prescriptionUIModel?.filter { !it.isEdit }
        if (list != null && list.isNotEmpty()) {
            list.forEach {
                it.isEdit = true
                it.isEdited = true
                it.filledPrescriptionDays = null
                it.enteredDosageUnitValue = null
                it.dosage_form_name_entered = it.dosage_form_name
                it.dosage_frequency_entered = null
                it.dosage_frequency_name_entered = null
                it.dosage_unit_name_entered = null
                it.instruction_entered = null
                it.dosage_unit_selected = null
            }
        }
        loadPrescriptionListData()
    }

    private fun createOrUpdatePrescription() {
        val list =
            prescriptionViewModel.prescriptionUIModel?.filter { it.isEdited || it.prescribed_since.isNullOrBlank() }
        list?.let { _ ->
            if (list.isNotEmpty()) {
                var errorList = ArrayList<String>()
                prescriptionViewModel.savePrescriptionList = ArrayList()
                list.forEachIndexed { index, it ->
                    var isValid = true
                    var invalidList = ArrayList<String>()
                    if (it.enteredDosageUnitValue.isNullOrBlank()) {
                        isValid = false
                        invalidList.add(getString(R.string.dosage))
                    }
                    it.dosage_unit_name_entered?.let {
                        if (it.isEmpty() || it == getString(R.string.please_select)) {
                            isValid = false
                            invalidList.add(getString(R.string.unit))
                        }
                    } ?: kotlin.run {
                        isValid = false
                        invalidList.add(getString(R.string.unit))
                    }
                    it.dosage_form_name_entered?.let {
                        if (it.isEmpty() || it == MedicalReviewConstant.DefaultID) {
                            isValid = false
                            invalidList.add(getString(R.string.form))
                        }
                    } ?: kotlin.run {
                        isValid = false
                        invalidList.add(getString(R.string.form))
                    }
                    it.dosage_frequency_name_entered?.let {
                        if (it.isEmpty() || it == getString(R.string.please_select)) {
                            isValid = false
                            invalidList.add(getString(R.string.frequency))
                        }
                    } ?: kotlin.run {
                        isValid = false
                        invalidList.add(getString(R.string.frequency))
                    }
                    if (it.filledPrescriptionDays?.toString().isNullOrBlank()) {
                        isValid = false
                        invalidList.add(getString(R.string.prescribed_days))
                    }
                    errorList.addAll(invalidList)
                    if (isValid) {
                        invalidList.clear()
                        showHideMedicineErrorMessage(
                            it.datetime,
                            it.medication_name,
                            ArrayList(),
                            View.GONE
                        )
                        val finalModel = PrescriptionModel(
                            _id = it._id,
                            medication = it.medication,
                            medication_name = it.medication_name,
                            dosage_unit_name = it.dosage_unit_name_entered,
                            dosage_unit_value = it.enteredDosageUnitValue,
                            dosage_form_name = it.dosage_form_name_entered,
                            dosage_frequency_name = it.dosage_frequency_name_entered,
                            dosage_frequency = it.dosage_frequency_entered,
                            prescribed_days = it.filledPrescriptionDays,
                            instruction_note = it.instruction_entered,
                            is_deleted = false,
                            dosage_unit = it.dosage_unit_selected,
                            classification_name = it.classification_name,
                            brand_name = it.brand_name
                        )
                        prescriptionViewModel.savePrescriptionList?.add(finalModel)
                    } else {
                        if (prescriptionViewModel.prescriptionUIModel != null && prescriptionViewModel.prescriptionUIModel!!.isNotEmpty()) {
                            showHideMedicineErrorMessage(
                                it.datetime,
                                it.medication_name,
                                invalidList,
                                View.VISIBLE
                            )
                        }
                        prescriptionViewModel.savePrescriptionList?.clear()
                        return@forEachIndexed
                    }
                }
                if (errorList.size <= 0) {
                    SignatureDialogFragment.newInstance(this)
                        .show(supportFragmentManager, SignatureDialogFragment.TAG)
                }
            } else {
                showErrorDialogue(getString(R.string.alert),getString(R.string.no_new_medicines_prescribed), false, {})
            }
        } ?: kotlin.run {
            showErrorDialogue(getString(R.string.alert),getString(R.string.no_new_medicines_prescribed), false, {})
        }
    }

    private fun showHideMedicineErrorMessage(
        index: Long?,
        medicationName: String?,
        invalidList: ArrayList<String>,
        visiblity: Int
    ) {
        index?.let {
            getViewByTag("${index}${medicationName}")?.let { view ->
                if (view is TextView) {
                    view.visibility = visiblity
                    if (invalidList.isNotEmpty()) {
                        view.text = "${getString(R.string.please_enter_details_prefix)} ${
                            invalidList.joinToString(separator = ", ")
                        }"
                    }
                }
            }
        }
    }

    override fun applySignature(signature: Bitmap) {
        updatePrescriptions(signature)
    }

    private fun updatePrescriptions(signatureBitmap: Bitmap) {
        signatureBitmap.let { signature ->
            val request = PatientPrescriptionModel(
                patient_track_id = prescriptionViewModel.patient_track_id,
                patient_visit_id = prescriptionViewModel.patient_visit_id,
                tenant_id = prescriptionViewModel.tenant_id,
                prescription = prescriptionViewModel.savePrescriptionList
            )
            prescriptionViewModel.createOrUpdatePrescription(
                signature,
                CommonUtils.getFilePath(prescriptionViewModel.patient_visit_id!!, context = this),
                request
            )
        }
    }

    override fun openMedicalHistory(prescriptionId: String) {
        prescriptionViewModel.getMedicationHistory(prescriptionId)
    }

    override fun updateView(isEmpty: Boolean) {
    }

    override fun deleteMedication(pos: Int, prescriptionId: String?) {
    }

    private fun getViewByTag(tag: Any): View? {
        return binding.root.findViewWithTag(tag)
    }
}