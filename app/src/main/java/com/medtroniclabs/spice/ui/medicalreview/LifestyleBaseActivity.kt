package com.medtroniclabs.spice.ui.medicalreview

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.common.DateUtils
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.LifeStyleManagement
import com.medtroniclabs.spice.databinding.ActivityLifestyleBaseBinding
import com.medtroniclabs.spice.db.tables.NutritionLifeStyle
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.TagListCustomView
import com.medtroniclabs.spice.ui.medicalreview.adapter.LifeStyleManagementAdapter
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.LifeStyleViewModel

class LifestyleBaseActivity : BaseActivity(), View.OnClickListener, LifeStyleInterface {

    private lateinit var binding: ActivityLifestyleBaseBinding
    private lateinit var adapter: LifeStyleManagementAdapter
    private val viewModel: LifeStyleViewModel by viewModels()
    private lateinit var tagListCustomView: TagListCustomView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLifestyleBaseBinding.inflate(layoutInflater)
        try {
            setMainContentView(
                binding.root,
                isToolbarVisible = true,
                getString(R.string.lifestyle_management),
                isHomeVisible = true
            )
            onNewIntent(intent)
            initializeView()
            setListeners()
            attachObservers()
            viewModel.getPatientLifestyleList()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun attachObservers() {

        viewModel.patientLifestyleList.observe(this) {resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                    viewModel.getLifeStyleList()
                    resourceState?.message?.let { message ->
                        showErrorDialogue(message, false, {})
                    }
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let {
                        viewModel.lifeStyleReferredList.value = ArrayList(it)
                        viewModel.getLifeStyleList()
                    }
                }
            }
        }

        viewModel.createLifestyleResponse.observe(this) { resourceState ->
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
                        finish()
                    }
                }
            }
        }

        viewModel.removeLifestyleResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { map->
                        val index= viewModel.lifeStyleReferredList.value?.indexOfFirst { (map[DefinedParams.ID] as String?) == it._id }
                        if (index != null) {
                            viewModel.lifeStyleReferredList.value?.removeAt(index)
                        }
                    }
                }
            }
        }

        viewModel.lifeStyleReferredList.observe(this) { list ->
            if (list.isNullOrEmpty())
                hideRecyclerView()
            else {
                showRecyclerView()
                adapter = LifeStyleManagementAdapter(this)
                adapter.submitData(list)
                binding.rvList.adapter = adapter
            }
        }

        viewModel.lifestyleList.observe(this) { list ->
            list?.let {
                val nutrition = list.find { it.name == DefinedParams.Nutrition }
                tagListCustomView.addChipItemList(
                    list,
                    if (nutrition?.name != null) arrayListOf(nutrition.name!!) else null
                )
            }
        }

        viewModel.newReferralData.observe(this) { model ->
            try {
                binding.bottomSheet.btnNext.isEnabled = model != null
                if (viewModel.lifeStyleReferredList.value != null)
                    viewModel.lifeStyleReferredList.value!!.let {
                        if (it.isNotEmpty() && it[0]._id == null)
                            it.removeAt(0)
                        if (model != null)
                            it.add(0, model)
                        viewModel.lifeStyleReferredList.setValue(it)
                    }
                else if (model != null)
                    viewModel.lifeStyleReferredList.value = arrayListOf(model)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun setListeners() {

        binding.bottomSheet.btnNext.setOnClickListener(this)
        binding.bottomSheet.btnBack.setOnClickListener(this)
        binding.etClinicalNotes.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {
            }

            override fun onTextChanged(p0: CharSequence?, p1: Int, p2: Int, p3: Int) {
                viewModel.newReferralData.value?.clinician_note = binding.etClinicalNotes.text?.toString()
            }

            override fun afterTextChanged(p0: Editable?) {}

        })
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.getStringExtra(IntentConstants.IntentPatientID)
            ?.let { viewModel.patientTrackId = it }
        intent?.getStringExtra(IntentConstants.IntentVisitId)?.let { viewModel.patientVisitId = it }
    }

    private fun initializeView() {
        tagListCustomView = TagListCustomView(this, binding.chipGroup) { isEmpty ->
            try {
                if (tagListCustomView.getSelectedTags().isEmpty())
                    viewModel.newReferralData.value = null
                else
                    populateList()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        hideRecyclerView()
        adapter = LifeStyleManagementAdapter(this)
        binding.rvList.layoutManager = LinearLayoutManager(binding.rvList.context ?: this)
        binding.rvList.adapter = adapter
    }

    private fun populateList() {
        val model = viewModel.newReferralData.value ?: LifeStyleManagement()
        model.lifestyle = tagListCustomView.getSelectedTags()
            .map { mod -> (mod as NutritionLifeStyle)._id }
            .toList()
        model.referred_for = tagListCustomView.getSelectedTags()
            .mapNotNull { mod -> (mod as NutritionLifeStyle).name }
            .joinToString(separator = ", ")
        model.patient_visit_id = viewModel.patientVisitId
        model.patient_track_id = viewModel.patientTrackId
        if (model.referred_by == null || model.referred_by_display == null) {
            SecuredPreference.getUserDetails().let { user ->
                model.referred_by = user._id
                model.referred_by_display = (user.first_name ?: "") + (user.last_name ?: "")
            }
        }
        model.referred_date = DateUtils.getCurrentDateTime(DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ)
        viewModel.newReferralData.value = model
    }

    private fun showRecyclerView() {
        binding.rvList.visibility = View.VISIBLE
        binding.tvNoData.visibility = View.GONE
    }

    private fun hideRecyclerView() {
        binding.rvList.visibility = View.GONE
        binding.tvNoData.visibility = View.VISIBLE
    }


    override fun onClick(mView: View?) {
        when (mView?.id) {
            binding.bottomSheet.btnNext.id -> {
                referLifestylePrograms()
            }
            binding.bottomSheet.btnBack.id -> {
                finish()
            }
        }
    }

    private fun referLifestylePrograms() {
        viewModel.newReferralData.value?.let {
            it.clinician_note = binding.etClinicalNotes.text.toString()
            viewModel.createPatientLifestyle(it)
        }
    }

    override fun removeElement(model: LifeStyleManagement) {
        if (model._id == null) {
            tagListCustomView.clearSelection()
            binding.etClinicalNotes.setText("")
        } else {
            viewModel.removePatientLifestyle(model._id)
        }
    }
}


interface LifeStyleInterface {
    fun removeElement(model: LifeStyleManagement)
}