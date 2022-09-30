package com.medtroniclabs.spice.ui.patientedit.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import com.medtroniclabs.spice.databinding.FragmentPatientViewBinding
import com.medtroniclabs.spice.formgeneration.FormResultViewer
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseFragment
import com.medtroniclabs.spice.ui.patientedit.viewmodel.PatientEditViewModel

class PatientViewFragment: BaseFragment() {

    lateinit var binding:FragmentPatientViewBinding

    private val viewModel: PatientEditViewModel by activityViewModels()

    private lateinit var formResultViewer: FormResultViewer


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentPatientViewBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeViews()
        attachObserver()

    }

    private fun attachObserver() {
        viewModel.formResponseLiveData.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    val formList = resourceState.data?.formLayout
                    formList?.let {
                        viewModel.patientID?.let {
                            viewModel.getPatientBasicDetail(it)
                        }
                    }
                }
            }
        }

        viewModel.patientDetailMap.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    viewModel.formResponseLiveData.value?.data?.let {
                        resourceState.data?.let { map ->
                            formResultViewer.populateResultViews(it.formLayout,map)
                        }
                    }
                }
            }
        }
    }

    private fun initializeViews() {
        formResultViewer = FormResultViewer(requireContext(),binding.llForm)
        viewModel.fetchWorkFlow(DefinedParams.Enrolment)
    }

    companion object {
        const val TAG = "PatientViewFragment"
    }
}