package com.mdtlabs.ncd.ui.medicalreview

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.data.model.LabTestModel
import com.mdtlabs.ncd.data.model.LabTestSearchResponse
import com.mdtlabs.ncd.databinding.ActivityInvestigationBinding
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.PatientDetailViewModel

class LabTestCreateActivity : BaseActivity(), View.OnClickListener {

    private lateinit var binding: ActivityInvestigationBinding
    private val labTestCreateAdapter = LabTestCreateAdapter()
    private val viewModel: PatientDetailViewModel by viewModels()
    private lateinit var myAdapter: AutoCompleteAdapter
    private var canSearch: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInvestigationBinding.inflate(layoutInflater)
        setMainContentView(binding.root, isToolbarVisible = true, getString(R.string.investigation))
        initializeView()
        attachObservers()
    }

    private fun loadSearchDropDown(searchResult: ArrayList<LabTestSearchResponse>) {
        myAdapter.setData(searchResult)
        binding.llSearch.etSearch.setAdapter(myAdapter)
        if (searchResult.size > 0 && canSearch)
            binding.llSearch.etSearch.showDropDown()
    }


    private fun attachObservers() {

        viewModel.searchResponse.observe(this) { resourceState ->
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
                    resourceState.data?.let {
                        loadSearchDropDown(it)
                    }
                }
            }
        }

        binding.llSearch.btnAdd.setOnClickListener(this)

        binding.llSearch.etSearch.setOnItemClickListener { adapterView, view, index, l ->
            canSearch = false
            viewModel.selectedLabTest = null
            viewModel.searchResponse.value?.data?.let {
                if (it.size > 0)
                    viewModel.selectedLabTest = it[index]
            }
            binding.llSearch.btnAdd.isEnabled = true
        }

        binding.llSearch.etSearch.threshold = 2

        binding.llSearch.etSearch.addTextChangedListener(textWatcher)

    }

    private val textWatcher = object : TextWatcher {
        override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {

        }

        override fun onTextChanged(text: CharSequence?, p1: Int, p2: Int, p3: Int) {

            binding.llSearch.btnAdd.isEnabled = !text.isNullOrEmpty()
            if (canSearch) {
                text?.toString()?.let {
                    if (it.isNotEmpty() && it.length % 2 == 0) {
                        viewModel.searchLabTest(it)
                    }
                }
            } else
                canSearch = true
        }

        override fun afterTextChanged(p0: Editable?) {

        }
    }

    private fun initializeView() {
        myAdapter = AutoCompleteAdapter(this)
        binding.rvTestList.layoutManager = LinearLayoutManager(binding.rvTestList.context ?: this)
        binding.rvTestList.adapter = labTestCreateAdapter
        hideRecyclerView()
    }

    override fun onClick(mView: View?) {

        when (mView) {
            binding.llSearch.btnAdd -> {
                addPatientLabTest()
            }
        }
    }

    private fun addPatientLabTest() {
        binding.llSearch.btnAdd.isEnabled = false

        binding.llSearch.etSearch.text?.toString()?.let {
            if (it.isNotEmpty()) {
                showRecyclerView()
                binding.llSearch.etSearch.setText("")
                val model = LabTestModel()
                model.is_referred = false
                model.is_reviewed = false
                if(viewModel.selectedLabTest != null)
                {
                    model.testName = viewModel.selectedLabTest?.name
                    model.labtest_id = viewModel.selectedLabTest?._id
                }
                else
                {
                    model.testName = it
                }

                labTestCreateAdapter.setData(model)
            }
        }
    }

    private fun showRecyclerView() {
        binding.rvTestList.visibility = View.VISIBLE
        binding.tvNoData.visibility = View.GONE
    }
    private fun hideRecyclerView() {
        binding.rvTestList.visibility = View.GONE
        binding.tvNoData.visibility = View.VISIBLE
    }
}