package com.medtroniclabs.spice.ui.medicalreview.pharamcist

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.common.StringConverter
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.FillPrescriptionRequest
import com.medtroniclabs.spice.data.model.PatientDetailsModel
import com.medtroniclabs.spice.databinding.ActivityPrescriptionRefillBinding
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.medicalreview.dialog.GeneralSuccessDialog
import com.medtroniclabs.spice.ui.medicalreview.pharamcist.viewmodel.PrescriptionRefillViewModel
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.PatientDetailViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PrescriptionRefillActivity : BaseActivity(), View.OnClickListener {

    lateinit var binding: ActivityPrescriptionRefillBinding

    private val viewModel: PrescriptionRefillViewModel by viewModels()

    private val patientViewModel: PatientDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPrescriptionRefillBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true)
        initView()
        attachObserver()
        viewModel.patient_track_id?.let { patient_tracker_id ->
            SecuredPreference.getSelectedSiteEntity()?.let {
                viewModel.getPatientRefillMedicationList(
                    FillPrescriptionRequest(
                        patient_tracker_id,
                        it.tenantId
                    )
                )
            }
        }
    }

    private fun attachObserver() {
        viewModel.fillPrescriptionUpdateRequest.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.ERROR -> {
                    resourceState.message?.let {
                        Toast.makeText(this, it, Toast.LENGTH_SHORT)
                            .show()
                    }
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    GeneralSuccessDialog.newInstance(this, getString(R.string.prescription), getString(R.string.prescription_saved_successfully))
                        .show(supportFragmentManager, GeneralSuccessDialog.TAG)
                }
            }
        }

        patientViewModel.patientDetailsResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.ERROR -> hideLoading()
                ResourceState.SUCCESS -> {
                    loadPatientInfo(resourceState.data)
                }
            }
        }

        viewModel.patientRefillMedicationList.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let {
                        if (it.size > 0) {
                            binding.btnDone.visibility = View.VISIBLE
                        } else {
                            binding.btnDone.visibility = View.GONE
                        }
                    } ?: kotlin.run {
                        binding.btnDone.visibility = View.GONE
                    }
                }
                ResourceState.ERROR -> {
                    hideLoading()

                }
            }
        }
    }

    private fun loadPatientInfo(data: PatientDetailsModel?) {
        data?.let {
            binding.tvProgramId.text = it.program_id ?: "-"
            binding.tvNationalId.text = it.national_id ?: "-"
            data.first_name?.let {
                val text = StringConverter.appendTexts(firstText = it, data.last_name)
                setTitle(
                    StringConverter.appendTexts(
                        firstText = text,
                        data.age?.toInt().toString(),
                        data.gender,
                        separator = "-"
                    )
                )
            }
            data.prescriber_details?.let { prescriberDetails ->
                val name = StringBuffer("")
                prescriberDetails.first_name?.let { firstName ->
                    name.append(firstName)
                }
                prescriberDetails.last_name?.let { lastName ->
                    name.append(" $lastName")
                }
                binding.tvPrescriberName.text =
                    if (name.isEmpty()) getString(R.string.hypen_symbol) else name
                prescriberDetails.phone_number?.let { prescriberNumber ->
                    binding.tvPrescriberNumber.text = prescriberNumber
                }
                prescriberDetails.last_refil_date?.let { lastRefillDate ->
                    binding.tvLastRefillDate.text = DateUtils.getLastRefillDate(lastRefillDate)
                }
            }
        }
    }

    private fun initView() {
        viewModel.patient_track_id = intent.getStringExtra(IntentConstants.IntentPatientID)
        viewModel.patient_visit_id = intent.getStringExtra(IntentConstants.IntentVisitId)
        patientViewModel.patientId = viewModel.patient_track_id
        replaceFragmentInId<PrescriptionRefillFragment>(binding.prescriptionRefillFragment.id)
        binding.btnDone.setOnClickListener(this)
        binding.btnCancel.setOnClickListener(this)
        patientViewModel.getPatientDetails(false, true)
    }


    private inline fun <reified fragment : Fragment> replaceFragmentInId(
        id: Int? = null,
        bundle: Bundle? = null,
        tag: String? = null
    ) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace<fragment>(id ?: binding.prescriptionRefillFragment.id, args = bundle, tag = tag)
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnDone -> {
                validateCountDifference()
            }
            R.id.btnCancel -> {
                finish()
            }
        }
    }

    private fun validateCountDifference() {
        viewModel.patientRefillMedicationList.value?.data?.let { list ->
            val differedQuantityList =
                list.filter { it.remaining_prescription_days != it.prescription_filled_days }
            if (differedQuantityList.isNotEmpty()) {
                QuantityDifferenceDialogue.newInstance()
                    .show(supportFragmentManager, QuantityDifferenceDialogue.TAG)
            } else {
                val filledValues =
                    list.filter { it.prescription_filled_days != null && it.prescription_filled_days != 0 }
                if (filledValues.isNotEmpty()) {
                    viewModel.patient_visit_id?.let { patient_visit_id ->
                        viewModel.patient_track_id?.let { patientId ->
                            SecuredPreference.getSelectedSiteEntity()?.let {
                                viewModel.fillPrescriptionUpdate(
                                    patientId,
                                    it.tenantId,
                                    patient_visit_id,
                                    viewModel.getFillPrescriptionList()
                                )
                            }
                        }
                    }
                } else {
                    Toast.makeText(this, getString(R.string.days_are_required), Toast.LENGTH_SHORT)
                        .show()
                }
            }
        }
    }

}