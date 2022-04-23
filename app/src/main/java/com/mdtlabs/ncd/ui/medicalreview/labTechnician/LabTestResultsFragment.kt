package com.mdtlabs.ncd.ui.medicalreview.labTechnician

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.data.model.LabTestListResponse
import com.mdtlabs.ncd.data.model.LabTestModel
import com.mdtlabs.ncd.databinding.FragmentLabtestResultsBinding
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseFragment
import com.mdtlabs.ncd.ui.medicalreview.dialog.AddLabTestResultDialog
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.LabTestViewModel

class LabTestResultsFragment : BaseFragment(), LabResultInterface {

    lateinit var binding: FragmentLabtestResultsBinding

    private val viewModel: LabTestViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentLabtestResultsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initView()
        attachObserver()
    }

    private fun attachObserver() {
        viewModel.labTestListResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    loadLabTestList(resourceState.data)
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
            }
        }

        viewModel.labTestResultResponse.observe(this) { resourceState ->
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
                        AddLabTestResultDialog(viewModel.editModel!!, true).show(
                            childFragmentManager,
                            AddLabTestResultDialog.TAG
                        )
                    }
                }
            }
        }
    }

    private fun loadLabTestList(data: LabTestListResponse?) {
        binding.tvNoRecord.visibility = View.GONE
        data?.patientLabTest?.let { listData ->
            if (listData.isEmpty()) {
                binding.rvLabTestList.visibility = View.GONE
                binding.tvNoRecord.visibility = View.VISIBLE
            } else {
                binding.rvLabTestList.visibility = View.VISIBLE
                binding.rvLabTestList.adapter = LabTestResultsAdapter(listData, this)
            }
        }
    }

    private fun initView() {
        binding.rvLabTestList.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLabTestList.addItemDecoration(
            DividerItemDecoration(
                requireContext(),
                DividerItemDecoration.VERTICAL
            )
        )
    }

    override fun selectedLabResult(result: LabTestModel) {
        result.labtest_id?.let { id ->
            viewModel.editModel = result
            viewModel.getLabTestResults(id, result.labtest_name)
        }
    }
}