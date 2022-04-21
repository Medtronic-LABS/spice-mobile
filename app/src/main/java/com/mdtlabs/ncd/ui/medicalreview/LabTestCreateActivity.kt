package com.mdtlabs.ncd.ui.medicalreview

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.LabTestModel
import com.mdtlabs.ncd.data.model.LabTestSearchResponse
import com.mdtlabs.ncd.databinding.ActivityInvestigationBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.medicalreview.adapter.AutoCompleteAdapter
import com.mdtlabs.ncd.ui.medicalreview.dialog.AddLabTestResultDialog
import com.mdtlabs.ncd.ui.medicalreview.viewmodel.LabTestViewModel

class LabTestCreateActivity : BaseActivity(), View.OnClickListener, LabTestInterface {

    private lateinit var binding: ActivityInvestigationBinding
    private lateinit var labTestCreateAdapter: LabTestCreateAdapter
    private val viewModel: LabTestViewModel by viewModels()
    private lateinit var myAdapter: AutoCompleteAdapter
    private var canSearch: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInvestigationBinding.inflate(layoutInflater)
        setMainContentView(binding.root, isToolbarVisible = true, getString(R.string.investigation))
        onNewIntent(intent)
        initializeView()
        setListeners()
        attachObservers()
        viewModel.getLabTestList()
    }

    private fun setListeners() {
        binding.llSearch.btnAdd.setOnClickListener(this)
        binding.bottomSheet.btnNext.setOnClickListener(this)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.getStringExtra(IntentConstants.IntentPatientID)?.let {
            viewModel.patientTrackId = it
        }
        intent?.getStringExtra(IntentConstants.IntentVisitId)?.let {
            viewModel.patientVisitId = it
        }
    }

    private fun loadSearchDropDown(searchResult: ArrayList<LabTestSearchResponse>) {
        myAdapter.setData(searchResult)
        binding.llSearch.etSearch.setAdapter(myAdapter)
        if (searchResult.size > 0 && canSearch)
            binding.llSearch.etSearch.showDropDown()
    }


    private fun attachObservers() {

        viewModel.labTestListResponse.observe(this) { resourceState ->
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
                        it.patientLabTest?.let { list ->
                            if (list.size > 0) {
                                showRecyclerView()
                                labTestCreateAdapter.submitData(list)
                            }
                        }
                    }
                }
            }
        }

        viewModel.referLabTestResponse.observe(this) { resourceState ->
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
                        viewModel.getLabTestList()
                        Toast.makeText(this, "Lab tests referred successfully", Toast.LENGTH_SHORT)
                            .show()
                    }
                }
            }
        }

        viewModel.resultDetailsResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { data ->
                        if(data.containsKey(DefinedParams.Patient_Labtest_Results))
                        {
                            val resultsData = data[DefinedParams.Patient_Labtest_Results] as List<Map<String, Any>>
                            labTestCreateAdapter.showResultDetails(resultsData)
                        }
                    }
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
                        AddLabTestResultDialog(viewModel.editModel!!).show(
                            supportFragmentManager,
                            AddLabTestResultDialog.TAG
                        )
                    }
                }
            }
        }

        viewModel.searchResponse.observe(this) { resourceState ->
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
                        loadSearchDropDown(it)
                    }
                }
            }
        }

        viewModel.isToRefer.observe(this) { isToRefer ->
            binding.bottomSheet.btnNext.isEnabled = (isToRefer != null && isToRefer)
        }

        binding.llSearch.etSearch.setOnItemClickListener { _, _, index, _ ->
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
        labTestCreateAdapter = LabTestCreateAdapter(this)
        myAdapter = AutoCompleteAdapter(this)
        binding.rvTestList.layoutManager = LinearLayoutManager(binding.rvTestList.context ?: this)
        binding.rvTestList.adapter = labTestCreateAdapter
        hideRecyclerView()
        binding.bottomSheet.btnNext.isEnabled = true
        binding.bottomSheet.btnNext.text = getString(R.string.fp_submit)
    }

    private fun fetchResults(model: LabTestModel) {
        viewModel.getResultDetails(model._id ?: "")
    }

    override fun onClick(mView: View?) {

        when (mView) {
            binding.llSearch.btnAdd -> {
                addPatientLabTest()
            }
            binding.bottomSheet.btnNext -> {
                referLabTest()
            }
        }
    }

    private fun referLabTest() {
        val adapterList = labTestCreateAdapter.getData()
        val labTests = ArrayList<LabTestModel>()
        adapterList.forEach {
            if (it.referred_date == null)
            {
                if(it.labtest_id.isNullOrEmpty())
                    it.labtest_id = DefinedParams.Other
                labTests.add(it)
            }
        }
        if (labTests.size > 0)
            viewModel.referLabTest(labTests)
        else
            Toast.makeText(this, "No Lab test to refer", Toast.LENGTH_SHORT).show()
    }

    private fun addPatientLabTest() {
        binding.llSearch.btnAdd.isEnabled = false

        binding.llSearch.etSearch.text?.toString()?.let {
            if (it.isNotEmpty()) {
                showRecyclerView()
                binding.llSearch.etSearch.setText("")
                val model = LabTestModel()
                model.is_reviewed = false
                SecuredPreference.getUserDetails().let { user ->
                    model.referred_by = user._id
                }

                if (viewModel.selectedLabTest != null) {
                    model.labtest_name = viewModel.selectedLabTest?.name
                    model.labtest_id = viewModel.selectedLabTest?._id
                } else {
                    model.labtest_name = it
                }
                viewModel.isToRefer.value = true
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

    private fun onEditClicked(model: LabTestModel?) {
        if (model?.labtest_id != null) {
            viewModel.editModel = model
            viewModel.getLabTestResults(model.labtest_id ?: "")
        }
    }

    override fun onItemSelected(model: LabTestModel, isRemove: Boolean, loadResult: Boolean) {
        if (loadResult)
            fetchResults(model)
        else if (!isRemove)
            onEditClicked(model)
    }

    override fun setButtonEnabled(isEnabled: Boolean) {
        viewModel.isToRefer.value = isEnabled
    }
}

interface LabTestInterface {
    fun onItemSelected(model: LabTestModel, isRemove: Boolean, loadResult: Boolean)
    fun setButtonEnabled(isEnabled: Boolean)
}