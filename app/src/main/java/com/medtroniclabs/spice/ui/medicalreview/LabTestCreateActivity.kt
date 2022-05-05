package com.medtroniclabs.spice.ui.medicalreview

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.hideKeyboard
import com.medtroniclabs.spice.appextensions.setError
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.LabTestModel
import com.medtroniclabs.spice.data.model.LabTestSearchResponse
import com.medtroniclabs.spice.databinding.ActivityInvestigationBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.medicalreview.adapter.AutoCompleteAdapter
import com.medtroniclabs.spice.ui.medicalreview.dialog.AddLabTestResultDialog
import com.medtroniclabs.spice.ui.medicalreview.dialog.GeneralSuccessDialog
import com.medtroniclabs.spice.ui.medicalreview.dialog.LabTestConfirmationDialog
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.LabTestViewModel
import java.util.*
import kotlin.collections.HashMap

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
        binding.bottomSheet.btnBack.setOnClickListener(this)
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
                            viewModel.labTestLists = ArrayList(list)
                            if (viewModel.labTestLists.size > 0) {
                                showRecyclerView()
                                labTestCreateAdapter = LabTestCreateAdapter(this)
                                labTestCreateAdapter.submitData(viewModel.labTestLists)
                                binding.rvTestList.adapter = labTestCreateAdapter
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
                    resourceState.message?.let {
                        Toast.makeText(this, it, Toast.LENGTH_SHORT).show()
                        viewModel.isToRefer.value = true
                    }
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let {
                        viewModel.getLabTestList()
                        Toast.makeText(this, getString(R.string.referred_successfully), Toast.LENGTH_SHORT)
                            .show()
                    }
                    finish()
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
                        val comment =
                            if (data.containsKey(DefinedParams.Comment)) data[DefinedParams.Comment] as String? else ""
                        if (data.containsKey(DefinedParams.Patient_Labtest_Results)) {
                            val resultsData =
                                data[DefinedParams.Patient_Labtest_Results] as List<Map<String, Any>>
                            labTestCreateAdapter.showResultDetails(resultsData, comment)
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
                        AddLabTestResultDialog(viewModel.editModel!!) { status ->
                            if(status){
                                GeneralSuccessDialog.newInstance(this, getString(R.string.lab_test), getString(R.string.lab_test_saved_successfully))
                                    .show(supportFragmentManager, GeneralSuccessDialog.TAG)
                            }
                        }.show(
                            supportFragmentManager,
                            AddLabTestResultDialog.TAG)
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

        viewModel.reviewResultResponse.observe(this) { resourceState ->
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
                        labTestCreateAdapter.updateReviewCommentsView()
                    }
                }
            }
        }

        viewModel.removeLabTestResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    resourceState.data?.let { result ->
                        Toast.makeText(
                            this,
                            result[DefinedParams.message] as String?
                                ?: getString(R.string.lab_test_deleted_successfully),
                            Toast.LENGTH_SHORT
                        ).show()

                        val model = result[DefinedParams.Other] as LabTestModel
                        val index = viewModel.labTestLists.indexOfFirst { model._id == it._id }
                        if (index >= 0)
                            viewModel.labTestLists.removeAt(index)
                        enableOrDisableSubmit()
                        viewModel.removeLabTestResponse.setError()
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

    private fun enableOrDisableSubmit() {
        val labTest = viewModel.labTestLists.find { it._id == null }
        binding.bottomSheet.btnNext.isEnabled = labTest != null
    }

    private val textWatcher = object : TextWatcher {
        override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {

        }

        override fun onTextChanged(text: CharSequence?, p1: Int, p2: Int, p3: Int) {

            binding.llSearch.btnAdd.isEnabled = !text.isNullOrEmpty()
            if (canSearch) {
                text?.toString()?.let {
                    if (it.isNotEmpty() && it.length > 1) {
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
                hideKeyboard(binding.llSearch.btnAdd)
                addPatientLabTest()
            }
            binding.bottomSheet.btnNext -> {
                referLabTest()
            }

            binding.bottomSheet.btnBack -> {
                finish()
            }
        }
    }

    private fun referLabTest() {
        val adapterList = labTestCreateAdapter.getData()
        val labTests = ArrayList<LabTestModel>()
        adapterList.forEach {
            if(it.referred_by != null && it.referred_by is Map<*, *>) {
                val primaryId = (it.referred_by as Map<String, Any>)
                if(primaryId.containsKey(DefinedParams.Primary_Id)) {
                    it.referred_by = primaryId[DefinedParams.Primary_Id] as String
                }
            }
            if (it.referred_date == null) {
                if (it.labtest_id.isNullOrEmpty())
                    it.labtest_id = DefinedParams.Other
                labTests.add(it)
            }
        }
        if (labTests.size > 0) {
            viewModel.isToRefer.value = false
            viewModel.referLabTest(labTests)
        } else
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
                    val map = HashMap<String, Any>()
                    map[DefinedParams.First_Name] = user.first_name ?: ""
                    map[DefinedParams.Last_Name] = user.last_name ?: ""
                    map[DefinedParams.Primary_Id] = user._id ?: ""
                    model.referred_by = map
                }

                model.referDateDisplay = DateUtils.getCurrentDateTime(DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ)

                if (viewModel.selectedLabTest != null) {
                    model.labtest_name = viewModel.selectedLabTest?.name
                    model.labtest_id = viewModel.selectedLabTest?._id
                } else {
                    model.labtest_name = it
                }
                viewModel.isToRefer.value = true
                viewModel.labTestLists.add(model)
                labTestCreateAdapter.submitData(viewModel.labTestLists)
                viewModel.selectedLabTest = null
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
            viewModel.getLabTestResults(model.labtest_id ?: "", model.labtest_name)
        }
    }

    override fun onItemSelected(model: LabTestModel, isRemove: Boolean, loadResult: Boolean) {
        if (loadResult)
            fetchResults(model)
        else if (isRemove)
            removeLabTest(model)
        else if (!isRemove)
            onEditClicked(model)
    }

    private fun removeLabTest(model: LabTestModel) {

        val adapterList = labTestCreateAdapter.getData()

        if (adapterList.isNullOrEmpty())
            hideRecyclerView()

        if (model._id != null) {
            val request = HashMap<String, Any>()
            request[DefinedParams.Primary_Id] = model._id
            SecuredPreference.getSelectedSiteEntity()?.tenantId?.let {
                request[DefinedParams.TenantId] = it
            }
            viewModel.removeLabTest(request, model)
        } else {
            val index =
                viewModel.labTestLists.indexOfFirst { it.labtest_name == model.labtest_name }
            if (index >= 0)
                viewModel.labTestLists.removeAt(index)
            enableOrDisableSubmit()
        }
    }

    override fun setButtonEnabled(isEnabled: Boolean) {
        viewModel.isToRefer.value = isEnabled
    }

    override fun reviewResults(model: LabTestModel) {
        val dialog = supportFragmentManager.findFragmentByTag(LabTestConfirmationDialog.TAG)

        if (dialog?.isVisible != true)
            LabTestConfirmationDialog(model).show(
                supportFragmentManager,
                LabTestConfirmationDialog.TAG
            )
    }
}

interface LabTestInterface {
    fun onItemSelected(model: LabTestModel, isRemove: Boolean, loadResult: Boolean)
    fun setButtonEnabled(isEnabled: Boolean)
    fun reviewResults(model: LabTestModel)
}