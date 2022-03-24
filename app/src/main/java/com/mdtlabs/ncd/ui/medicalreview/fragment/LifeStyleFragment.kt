package com.mdtlabs.ncd.ui.medicalreview.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.activityViewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.PatientLifeStyleRequest
import com.mdtlabs.ncd.data.model.PatientLifeStyleResponse
import com.mdtlabs.ncd.databinding.FragmentLifeStyleBinding
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseFragment
import com.mdtlabs.ncd.ui.medicalreview.LifeCycleConstants
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.LifeStyleViewModel

class LifeStyleFragment : BaseFragment() {

    private lateinit var binding: FragmentLifeStyleBinding

    private val viewModel: LifeStyleViewModel by activityViewModels()

    companion object {
        const val PATIENT_TRACK_ID = "Patient_Track_ID"
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentLifeStyleBinding.inflate(layoutInflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        apiCalls()
        attachObserver()
    }

    private fun apiCalls() {
        arguments?.let { arguments ->
            if (arguments.containsKey(PATIENT_TRACK_ID)) {
                val patientTrackId =
                    arguments.getSerializable(PATIENT_TRACK_ID) as String

                SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
                    viewModel.getPatientLifeStyleDetails(
                        PatientLifeStyleRequest(
                            patientTrackId,
                            siteEntity.tenantId
                        )
                    )
                }
            }
        }
    }

    private fun attachObserver() {
        viewModel.patientLifeStyleResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    Toast.makeText(requireContext(), "Some error occurred", Toast.LENGTH_SHORT)
                        .show()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let {
                        loadLifeStyleData(it)
                    }
                }
            }
        }
    }

    private fun loadLifeStyleData(it: PatientLifeStyleResponse) {
        it.items?.forEachIndexed { index, lifeStyle ->

            val comment = if (lifeStyle.comments.toString()
                    .isEmpty()
            ) getString(R.string.separator_hyphen) else lifeStyle.comments.toString()

            binding.apply {
                when (lifeStyle.lifestyle_type) {
                    LifeCycleConstants.SMOKING -> {
                        val s = getString(R.string.lifestyle_smoking).replace(
                            getString(R.string.separator_hyphen),
                            comment
                        )
                        tvSmoking?.text = s
                    }
                    LifeCycleConstants.ALCOHOL -> {
                        val s = getString(R.string.lifestyle_alcohol).replace(
                            getString(R.string.separator_hyphen),
                            comment
                        )
                        tvAlcohol?.text = s
                    }
                    LifeCycleConstants.DIET_NUTRITION -> {
                        val s = getString(R.string.lifestyle_diet_nutrition).replace(
                            getString(R.string.separator_hyphen),
                            comment
                        )
                        tvDietNutrition?.text = s
                    }
                    LifeCycleConstants.PHYSICAL_ACTIVITY -> {
                        val s = getString(R.string.lifestyle_physical_activity).replace(
                            getString(R.string.separator_hyphen),
                            comment
                        )
                        tvPhysicalActivity?.text = s
                    }
                }
            }
        }
    }
}