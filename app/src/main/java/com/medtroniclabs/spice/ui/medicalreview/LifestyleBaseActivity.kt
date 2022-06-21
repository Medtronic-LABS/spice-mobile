package com.medtroniclabs.spice.ui.medicalreview

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.data.model.LifeStyleManagement
import com.medtroniclabs.spice.databinding.ActivityLifestyleBaseBinding
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.TagListCustomView
import com.medtroniclabs.spice.ui.medicalreview.adapter.LifeStyleManagementAdapter
import com.medtroniclabs.spice.ui.medicalreview.viewmodel.LifeStyleViewModel
import java.util.*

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
                getString(R.string.lifestyle_management)
            )
            onNewIntent(intent)
            initializeView()
            setListeners()
            attachObservers()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun attachObservers() {
        viewModel.lifestyleList.observe(this) { list ->
            list?.let {
                tagListCustomView.addChipItemList(list)
            }
        }
    }

    private fun setListeners() {
        binding.bottomSheet.btnNext.setOnClickListener(this)
        binding.bottomSheet.btnBack.setOnClickListener(this)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.getStringExtra(IntentConstants.IntentPatientID)
            ?.let { viewModel.patientTrackId = it }
        intent?.getStringExtra(IntentConstants.IntentVisitId)?.let { viewModel.patientVisitId = it }
    }

    private fun initializeView() {
        viewModel.getLifeStyleList()
        tagListCustomView = TagListCustomView(this, binding.chipGroup) { isEmpty ->

        }
        hideRecyclerView()
        adapter = LifeStyleManagementAdapter(this)
        binding.rvList.layoutManager = LinearLayoutManager(binding.rvList.context ?: this)
        adapter.submitData(getList())
        binding.rvList.adapter = adapter
    }

    private fun getList(): ArrayList<LifeStyleManagement> {
        val list = ArrayList<LifeStyleManagement>()
        return list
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

            }
            binding.bottomSheet.btnBack.id -> {
                finish()
            }
        }
    }
}


interface LifeStyleInterface {

}