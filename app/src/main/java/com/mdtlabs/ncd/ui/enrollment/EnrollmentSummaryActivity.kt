package com.mdtlabs.ncd.ui.enrollment

import android.os.Bundle
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.ActivityEnrollmentSummaryBinding
import com.mdtlabs.ncd.formgeneration.EnrollmentSummaryReporter
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.enrollment.viewmodel.EnrollmentSummaryViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class EnrollmentSummaryActivity : BaseActivity() {
    lateinit var binding: ActivityEnrollmentSummaryBinding
    private val viewModel: EnrollmentSummaryViewModel by viewModels()

    private lateinit var enrollmentSummaryReporter: EnrollmentSummaryReporter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEnrollmentSummaryBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            true,
            getString(R.string.screening_summary),
            isHomeVisible = false,
            isBackVisible = false
        )
        initializeFormReporter()
        attachObserver()
        viewModel.getEnrollmentSummary()
    }

    private fun attachObserver() {

        viewModel.enrollmentSummaryLiveData.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    val enrollmentSummaryData = resourceState.data
                    enrollmentSummaryData?.let { summaryData ->
                        enrollmentSummaryReporter.populateViews(summaryData)
                    }
                }
            }
        })
    }

    private fun initializeFormReporter() {
        enrollmentSummaryReporter = EnrollmentSummaryReporter(this, binding.llFamilyRoot)
    }

}