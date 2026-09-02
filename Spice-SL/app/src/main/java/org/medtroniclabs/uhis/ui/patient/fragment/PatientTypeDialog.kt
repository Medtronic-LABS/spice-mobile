package org.medtroniclabs.uhis.ui.patient.fragment

import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.setDialogPercent
import org.medtroniclabs.uhis.appextensions.setDialogPercentForWidth
import org.medtroniclabs.uhis.appextensions.showToast
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.CommonUtils.checkIsTablet
import org.medtroniclabs.uhis.data.registration.UpdatePrescribedFacilityRequest
import org.medtroniclabs.uhis.databinding.DialogControlledPatientStatusBinding
import org.medtroniclabs.uhis.db.entity.HealthFacilityEntity
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.formgeneration.utility.CustomSpinnerAdapter
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.BaseDialogFragment
import org.medtroniclabs.uhis.ui.SignedNumberDialog
import org.medtroniclabs.uhis.ui.patient.viewmodel.PatientTypeViewModel

@AndroidEntryPoint
class PatientTypeDialog(
    private val memberId: String,
    private val sites: ArrayList<HealthFacilityEntity>,
) :
    BaseDialogFragment(), View.OnClickListener {
    private var binding by viewBinding<DialogControlledPatientStatusBinding>()
    private val viewModel: PatientTypeViewModel by activityViewModels()

    private var adapter: CustomSpinnerAdapter? = null

    companion object {
        const val TAG = "PatientTypeDialog"

        fun newInstance(
            memberId: String,
            sites: ArrayList<HealthFacilityEntity>,
        ) = PatientTypeDialog(memberId, sites)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        binding = DialogControlledPatientStatusBinding.inflate(inflater, container, false)
        isCancelable = false
        dialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        isCancelable = false
        initViews()
        setObservers()
        setListeners()
    }

    private fun setListeners() {
        if (viewModel.isNonProdEnv()) {
            binding.labelHeader.titleView.setOnLongClickListener {
                SignedNumberDialog.show(requireContext(), viewModel.prescribedFacilityDaysMagnitude) {
                    viewModel.prescribedFacilityDaysMagnitude = it
                    requireContext().showToast("Prescribed facility days magnitude : ${viewModel.prescribedFacilityDaysMagnitude}")
                }
                true
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (CommonUtils.checkIsLargeTablet(requireContext()) || checkIsTablet(requireContext())) {
            setDialogPercent(getWidthPercentage(), getHeightPercentage())
        } else {
            // Phone: wide enough for status text; height wraps to content (avoids tall empty dialog).
            setDialogPercentForWidth(90)
        }
    }

    private fun getHeightPercentage(): Int {
        val orientation = resources.configuration.orientation
        return if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
            60
        } else {
            45
        }
    }

    private fun getWidthPercentage(): Int {
        val orientation = resources.configuration.orientation
        return if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
            45
        } else {
            75
        }
    }

    private fun setObservers() {
        viewModel.patientTypeMap.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }

                ResourceState.SUCCESS -> {
                    hideLoading()
                    closeDialog()
                }

                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState?.message?.let { message ->
                        (activity as BaseActivity).showErrorDialogue(
                            getString(R.string.error),
                            message,
                            isNegativeButtonNeed = false,
                        ) {}
                    }
                }
            }
        }
    }

    private fun closeDialog() {
        dismiss()
    }

    private fun loadSites(data: ArrayList<HealthFacilityEntity>) {
        adapter = CustomSpinnerAdapter(requireContext())
        val dropDownList = ArrayList<Map<String, Any>>()
        dropDownList.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.DEFAULT_ID_LABEL,
                DefinedParams.ID to DefinedParams.DEFAULT_SELECT_ID,
            ),
        )
        data.forEach { facility ->
            // API expects healthFacilityId as the facility fhirId (numeric).
            val healthFacilityId = facility.fhirId?.toLongOrNull() ?: facility.id
            dropDownList.add(
                hashMapOf<String, Any>(
                    DefinedParams.NAME to facility.name,
                    DefinedParams.ID to healthFacilityId,
                ),
            )
        }
        adapter?.setData(dropDownList)
        binding.etSitesSpinner.adapter = adapter
        binding.etSitesSpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    adapterView: AdapterView<*>?,
                    view: View?,
                    pos: Int,
                    itemId: Long,
                ) {
                    binding.btnSubmit.isEnabled = pos > 0
                }

                override fun onNothingSelected(p0: AdapterView<*>?) {
                }
            }
    }

    private fun initViews() {
        binding.labelHeader.ivClose.safeClickListener(this)
        binding.btnCancel.safeClickListener(this)
        binding.btnSubmit.safeClickListener(this)
        loadSites(sites)
    }

    override fun onClick(mView: View?) {
        when (mView?.id) {
            binding.labelHeader.ivClose.id, binding.btnCancel.id -> {
                baseViewModel.setAnalyticsData(eventName = AnalyticsDefinedParams.DOWNWARD_REFERRAL_DIALOG_CLOSE)
                closeDialog()
            }

            binding.btnSubmit.id -> {
                baseViewModel.setAnalyticsData(eventName = AnalyticsDefinedParams.DOWNWARD_REFERRAL_DIALOG_SUBMIT)
                val selectedItem =
                    adapter?.getData(position = binding.etSitesSpinner.selectedItemPosition)
                val healthFacilityId = selectedItem
                    ?.get(DefinedParams.ID)
                    ?.toString()
                    ?.toLongOrNull()
                    ?.takeIf { it != DefinedParams.DEFAULT_SELECT_ID }
                if (healthFacilityId != null) {
                    viewModel.updatePrescribedFacility(
                        requireContext(),
                        UpdatePrescribedFacilityRequest(
                            memberId = memberId,
                            healthFacilityId = healthFacilityId,
                        ),
                    )
                }
            }
        }
    }

    fun showLoading() {
        binding.loadingProgress.visibility = View.VISIBLE
    }

    fun hideLoading() {
        binding.loadingProgress.visibility = View.GONE
    }

    override fun getUserJourney(): String = AnalyticsDefinedParams.DOWNWARD_REFERRAL_DIALOG
}
