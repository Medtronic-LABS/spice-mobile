package com.mdtlabs.ncd.ui.medicalreview

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.data.model.MedicationSearchReqModel
import com.mdtlabs.ncd.data.model.MedicationSearchRespModel
import com.mdtlabs.ncd.databinding.ActivityPrescriptionBinding
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel

class PrescriptionActivity : BaseActivity(), View.OnClickListener {
    private lateinit var binding: ActivityPrescriptionBinding
    private val viewModel: PatientDetailViewModel by viewModels()
    private lateinit var adapter: MedicationAdapter
    private lateinit var searchAdapter: MedicationSearchAdapter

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
    }

    private fun generateSuggestions(medicationSearchRespModel: MedicationSearchRespModel) {
        val searchResults = ArrayList<String>()
        medicationSearchRespModel.items?.forEach {
            searchResults.add("${it.brand_name}, ${it.brand_name}, ${it.medication_name}")
        }
        searchAdapter.setData(searchResults)
    }

    private fun clickListeners() {
        binding.btnAddMedicine?.setOnClickListener(this)
    }

    private fun initializeView() {
        adapter = MedicationAdapter()
        searchAdapter = MedicationSearchAdapter()

        binding.apply {
            rvPrescriptionList?.apply {
                layoutManager = LinearLayoutManager(context)
                adapter = adapter
            }
            etPrescriptionSearch?.apply {
                setOnItemClickListener { parent, view, position, id ->
                    viewModel.selectedMedication = null
                    viewModel.medicationSearchResponse.value?.data?.items?.let {
                        if (it.size > 0)
                            viewModel.selectedMedication = it[position]
                    }
                    btnAddMedicine?.isEnabled = true
                }
                threshold = 1
                addTextChangedListener(medicationSearchListener)
            }
        }

        hideRecyclerView()
    }

    private val medicationSearchListener = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {
        }

        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            viewModel.searchMedication(MedicationSearchReqModel(s.toString()))
        }

        override fun afterTextChanged(s: Editable?) {
        }
    }

    override fun onClick(mView: View?) {
        when (mView) {
            binding.btnAddMedicine -> {
                binding.btnAddMedicine?.isEnabled = false
                binding.etPrescriptionSearch?.text?.toString()?.let {
                    if (it.isNotEmpty()) {
                        showRecyclerView()
                        binding.etPrescriptionSearch?.setText("")
                        viewModel.selectedMedication?.let {
                            adapter.setData(it)
                        }
                    }
                }
            }
        }
    }

    private fun showRecyclerView() {
        binding.rvPrescriptionList?.visibility = View.VISIBLE
        binding.tvNoData?.visibility = View.GONE
    }

    private fun hideRecyclerView() {
        binding.rvPrescriptionList?.visibility = View.GONE
        binding.tvNoData?.visibility = View.VISIBLE
    }
}