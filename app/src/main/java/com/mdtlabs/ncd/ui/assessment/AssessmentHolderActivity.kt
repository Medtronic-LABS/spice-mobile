package com.mdtlabs.ncd.ui.assessment

import android.os.Bundle
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.ActivityAssessmentHolderBinding
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity

class AssessmentHolderActivity : BaseActivity() {

    lateinit var binding: ActivityAssessmentHolderBinding

    private val viewModel: AssessmentViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAssessmentHolderBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.assessment), isHomeVisible = true, callbackHome = {
            onHomeIconClicked()
        })
        initializeView()
    }

    private fun initializeView() {
        loadFragment(1)
        attachObserver()
    }

    private fun attachObserver() {
        viewModel.assessmentResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    loadFragment(2)
                }
            }
        }
    }

    private fun loadFragment(status: Int) {

        val fragmentTransaction = supportFragmentManager.beginTransaction()

        when (status) {
            1 -> {
                fragmentTransaction.replace(
                    R.id.fragment_container_assessment,
                    AssessmentFragment()
                ).commit()
            }
            2 -> {
                fragmentTransaction.replace(
                    R.id.fragment_container_assessment,
                    AssessmentSummaryFragment()
                ).commit()
            }
        }
    }

}