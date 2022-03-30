package com.mdtlabs.ncd.ui.medicalreview

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.widget.AppCompatSpinner
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.lifecycle.MutableLiveData
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.hideKeyboard
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.MedicationSearchReqModel
import com.mdtlabs.ncd.data.model.PatientPrescriptionModel
import com.mdtlabs.ncd.data.model.PrescriptionModel
import com.mdtlabs.ncd.databinding.ActivityPrescriptionBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.Resource
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.medicalreview.dialog.MedicationHistoryDialogFragment
import com.mdtlabs.ncd.ui.medicalreview.dialog.SignatureDialogFragment
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PrescriptionViewModel
import java.io.File

class PrescriptionActivity : BaseActivity(), View.OnClickListener, SignatureListener,
    MedicationListener {

    private lateinit var binding: ActivityPrescriptionBinding

    private val viewModel: PatientDetailViewModel by viewModels()
    private val prescriptionViewModel: PrescriptionViewModel by viewModels()

    private lateinit var searchAdapter: MedicationSearchAdapter
    private lateinit var medicationAdapter: MedicationAdapter
    private lateinit var discontinuedMedicationAdapter: DiscontinuedMedicationAdapter

    private var deletedPos: Int? = null
    private var signatureBitmap: Bitmap? = null

    private var newlyAddedMedicines = ArrayList<PrescriptionModel>()
    private var editedMedicines = ArrayList<PrescriptionModel>()

    private var needDiscontinuedListRefresh = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPrescriptionBinding.inflate(layoutInflater)
        setMainContentView(binding.root, isToolbarVisible = true, getString(R.string.prescription))
        initializeView()
        clickListeners()
        attachObservers()
    }

    private fun attachObservers() {
        viewModel.medicationSearchResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                }
                ResourceState.ERROR -> {
                    Toast.makeText(this, "Some error occurred", Toast.LENGTH_SHORT).show()
                }
                ResourceState.SUCCESS -> {
                    resourceState.data?.let {
                        generateSuggestions(it)
                    }
                }
            }
        }
        //Prescription observers
        prescriptionViewModel.createPrescriptionLiveDate.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    Toast.makeText(this, "Some error occurred", Toast.LENGTH_SHORT).show()
                }
                ResourceState.SUCCESS -> {
                    resourceState.data?.message?.let {
                        Toast.makeText(this, it, Toast.LENGTH_SHORT).show()
                    }
                    if (editedMedicines.isNullOrEmpty()) {
                        signatureBitmap = null
                        fetchPrescriptions(false) //Create Medication
                    } else {
                        updatePrescriptions()
                    }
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
                    Toast.makeText(this, "Some error occurred", Toast.LENGTH_SHORT).show()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.message?.let {
                        Toast.makeText(this, it, Toast.LENGTH_SHORT).show()
                    }
                    fetchPrescriptions(false) //Update Medication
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
                    Toast.makeText(this, "Some error occurred", Toast.LENGTH_SHORT).show()
                }
                ResourceState.SUCCESS -> {
                    resourceState.data?.let {
                        medicationAdapter = MedicationAdapter(it, this)
                        binding.rvMedicationList.layoutManager = LinearLayoutManager(this)
                        binding.rvMedicationList.adapter = medicationAdapter
                        if (it.size > 0) {
                            showRecyclerView()
                        } else {
                            hideRecyclerView()
                        }
                        if (needDiscontinuedListRefresh) {
                            needDiscontinuedListRefresh = false
                            fetchPrescriptions(true)
                        } else {
                            hideLoading()
                        }
                    }
                }
            }
        }
        prescriptionViewModel.discontinuedMedicationListLiveDate.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    Toast.makeText(this, "Some error occurred", Toast.LENGTH_SHORT).show()
                }
                ResourceState.SUCCESS -> {
                    resourceState.data?.let {
                        if (it.size > 0) {
                            discontinuedMedicationAdapter = DiscontinuedMedicationAdapter(it, this)
                            binding.rvDiscontinuedMedicationList.layoutManager =
                                LinearLayoutManager(this)
                            binding.rvDiscontinuedMedicationList.adapter =
                                discontinuedMedicationAdapter
                            showDMRecyclerView()
                        } else {
                            hideDMRecyclerView()
                        }
                    }
                    hideLoading()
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
                    Toast.makeText(this, "Some error occurred", Toast.LENGTH_SHORT).show()
                }
                ResourceState.SUCCESS -> {
                    //Don't call hideLoading() here
                    resourceState.data?.message?.let {
                        Toast.makeText(this, it, Toast.LENGTH_SHORT).show()
                    }
                    deletedPos?.let {
                        medicationAdapter.deleteData(it)
                    }
                    needDiscontinuedListRefresh = true
                    fetchPrescriptions(false) //Remove Medication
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
                    Toast.makeText(this, "Some error occurred", Toast.LENGTH_SHORT).show()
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
    }

    private fun generateSuggestions(responseModel: ArrayList<PrescriptionModel>) {
        val searchResults = ArrayList<String>()
        responseModel.forEach {
            searchResults.add("${it.medication_name}, ${it.brand_name}, ${it.dosage_form_name}")
        }
        searchAdapter.setData(searchResults)
        binding.etPrescriptionSearch.setAdapter(searchAdapter)
    }

    private fun clickListeners() {
        binding.btnAddMedicine.setOnClickListener(this)
        binding.tvDiscontinuedMedication.setOnClickListener(this)
        binding.btnPrescribe.setOnClickListener(this)
    }

    private fun initializeView() {
        searchAdapter = MedicationSearchAdapter()

        binding.etPrescriptionSearch.apply {
            setOnItemClickListener { _, _, position, _ ->
                hideKeyboard(this)
                viewModel.selectedMedication = null
                viewModel.medicationSearchResponse.value?.data?.let {
                    if (it.size > 0) {
                        viewModel.selectedMedication = it[position]
                    }
                }
                binding.btnAddMedicine.isEnabled = true
            }
            threshold = 1
            addTextChangedListener(medicationSearchListener)
        }

        hideRecyclerView()
        hideDMRecyclerView()

        prescriptionViewModel.patient_track_id =
            intent.getStringExtra(IntentConstants.IntentPatientID)
        prescriptionViewModel.patient_visit_id =
            intent.getStringExtra(IntentConstants.IntentVisitId)
        prescriptionViewModel.tenant_id = SecuredPreference.getSelectedSiteEntity()?.tenantId

        needDiscontinuedListRefresh = true
        fetchPrescriptions(false) //Initial Call
    }

    private fun fetchPrescriptions(flag: Boolean) {
        val liveDate: MutableLiveData<Resource<ArrayList<PrescriptionModel>>> =
            if (flag) prescriptionViewModel.discontinuedMedicationListLiveDate else prescriptionViewModel.prescriptionListLiveDate
        prescriptionViewModel.getPrescriptionList(flag, liveDate)
    }

    private val medicationSearchListener = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
        }

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            if (count > 0) {
                viewModel.searchMedication(MedicationSearchReqModel(s.toString()))
            }
        }

        override fun afterTextChanged(s: Editable?) {
        }
    }

    override fun onClick(mView: View?) {
        when (mView) {
            binding.btnAddMedicine -> {
                binding.btnAddMedicine.isEnabled = false
                binding.etPrescriptionSearch.text?.toString()?.let { searchText ->
                    if (searchText.isNotEmpty()) {
                        showRecyclerView()
                        binding.etPrescriptionSearch.setText("")
                        viewModel.selectedMedication?.let {
                            medicationAdapter.setData(it)
                        }
                    }
                }
            }
            binding.tvDiscontinuedMedication -> {
                if (binding.llDiscontinuedMedication.visibility == View.VISIBLE) {
                    binding.llDiscontinuedMedication.visibility = View.GONE
                    binding.tvDiscontinuedMedication.text =
                        getString(R.string.view_discontinued_medication)
                } else {
                    binding.llDiscontinuedMedication.visibility = View.VISIBLE
                    binding.tvDiscontinuedMedication.text =
                        getString(R.string.hide_discontinued_medication)
                }
            }
            binding.btnPrescribe -> {
                createOrUpdatePrescriptions()
            }
        }
    }

    private fun getFilePath(): File {
        val cw = ContextWrapper(this)
        val directory = cw.getDir(viewModel.patientId, Context.MODE_PRIVATE)
        return File(directory, DefinedParams.SIGN_DIR)
    }

    private fun showRecyclerView() {
        binding.apply {
            rvMedicationList.visibility = View.VISIBLE
            tvNoData.visibility = View.GONE
            btnPrescribe.isEnabled = true
        }
    }

    private fun hideRecyclerView() {
        binding.apply {
            rvMedicationList.visibility = View.GONE
            tvNoData.visibility = View.VISIBLE
            btnPrescribe.isEnabled = false
        }
    }

    private fun showDMRecyclerView() {
        binding.apply {
            rvDiscontinuedMedicationList.visibility = View.VISIBLE
            tvDMNoData.visibility = View.GONE
        }
    }

    private fun hideDMRecyclerView() {
        binding.apply {
            rvDiscontinuedMedicationList.visibility = View.GONE
            tvDMNoData.visibility = View.VISIBLE
        }
    }

    override fun applySignature(signature: Bitmap) {
        signatureBitmap = signature

        if (!newlyAddedMedicines.isNullOrEmpty())
            createPrescriptions()
        else if (!editedMedicines.isNullOrEmpty())
            updatePrescriptions()
    }

    private fun createPrescriptions() {
        signatureBitmap?.let { signature ->
            val request = PatientPrescriptionModel(
                patient_track_id = prescriptionViewModel.patient_track_id,
                patient_visit_id = prescriptionViewModel.patient_visit_id,
                tenant_id = prescriptionViewModel.tenant_id,
                prescription = newlyAddedMedicines
            )
            prescriptionViewModel.createOrUpdatePrescription(
                signature,
                getFilePath(), request,
                prescriptionViewModel.createPrescriptionLiveDate,
                false
            )
        }
    }

    private fun updatePrescriptions() {
        signatureBitmap?.let { signature ->
            val request = PatientPrescriptionModel(
                patient_track_id = prescriptionViewModel.patient_track_id,
                patient_visit_id = prescriptionViewModel.patient_visit_id,
                tenant_id = prescriptionViewModel.tenant_id,
                prescription = editedMedicines
            )
            prescriptionViewModel.createOrUpdatePrescription(
                signature,
                getFilePath(), request,
                prescriptionViewModel.updatePrescriptionLiveDate,
                true
            )
        }
    }

    override fun openMedicalHistory(prescriptionId: String) {
        prescriptionViewModel.getMedicationHistory(prescriptionId)
    }

    override fun updateView(isEmpty: Boolean) {
        if (isEmpty)
            hideRecyclerView()
        else
            showRecyclerView()
    }

    override fun deleteMedication(pos: Int, prescriptionId: String?) {
        prescriptionId?.let {
            deletedPos = pos
            prescriptionViewModel.removePrescription(it)
        }
    }

    private fun createOrUpdatePrescriptions() {
        newlyAddedMedicines.clear()
        editedMedicines.clear()

        val itemCount = binding.rvMedicationList.childCount
        for (i in 0 until itemCount) {
            val recycleView = binding.rvMedicationList.getChildAt(i)

            val ivDeleteMedication = recycleView.findViewById<ImageView>(R.id.ivDeleteMedication)
            val ivEditMedication = recycleView.findViewById<ImageView>(R.id.ivEditMedication)

            val existingPrescription =
                ivDeleteMedication.visibility == View.VISIBLE && ivEditMedication.visibility == View.VISIBLE

            if (!existingPrescription) {
                val clHeader = recycleView.findViewById<ConstraintLayout>(R.id.clHeader)
                val model = clHeader.tag as PrescriptionModel

                val etDosage = recycleView.findViewById<EditText>(R.id.etDosage)
                val spinnerFrequency =
                    recycleView.findViewById<AppCompatSpinner>(R.id.spinnerFrequency)
                val etPrescribedDays = recycleView.findViewById<EditText>(R.id.etPrescribedDays)
                val etInstruction = recycleView.findViewById<EditText>(R.id.etInstruction)

                model.let {
                    val finalModel: PrescriptionModel
                    if (ivDeleteMedication.visibility == View.VISIBLE) {
                        finalModel = PrescriptionModel(
                            _id = it._id,
                            medication = it._id,
                            medication_name = it.medication_name,
                            dosage_unit_name = it.dosage_unit_name,
                            dosage_unit_value = etDosage.text.toString(),
                            dosage_form_name = it.dosage_form_name,
                            dosage_frequency_name = spinnerFrequency.selectedItem.toString(),
                            dosage_frequency = it.dosage_unit, //changes required
                            prescribed_days = etPrescribedDays.text.toString().toInt(),
                            instruction_note = etInstruction.text.toString(),
                            is_deleted = false
                        )
                        editedMedicines.add(finalModel)
                    } else {
                        finalModel = PrescriptionModel(
                            medication = it._id,
                            medication_name = it.medication_name,
                            dosage_unit_name = it.dosage_unit_name,
                            dosage_unit_value = etDosage.text.toString(),
                            dosage_form_name = it.dosage_form_name,
                            dosage_frequency_name = spinnerFrequency.selectedItem.toString(),
                            dosage_frequency = it.dosage_unit, //changes required
                            prescribed_days = etPrescribedDays.text.toString().toInt(),
                            instruction_note = etInstruction.text.toString(),
                            is_deleted = false
                        )
                        newlyAddedMedicines.add(finalModel)
                    }
                }
            }
        }

        if (newlyAddedMedicines.isNullOrEmpty() && editedMedicines.isNullOrEmpty())
            Toast.makeText(this, "No new medicines found", Toast.LENGTH_SHORT).show()
        else
            SignatureDialogFragment.newInstance(this)
                .show(supportFragmentManager, SignatureDialogFragment.TAG)
    }
}