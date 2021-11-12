package com.mdtlabs.ncd.ui.enrollment

import android.os.Bundle
import android.widget.SearchView
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.databinding.ActivityPatientListBinding
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.enrollment.viewmodel.PatientListViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PatientListActivity : BaseActivity() {
    lateinit var binding: ActivityPatientListBinding
    private lateinit var patientAdapter: PatientListAdapter

    private val viewModel: PatientListViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPatientListBinding.inflate(layoutInflater)
        setMainContentView(binding.root, false)

        init()

        viewModel.getPatientList()
    }

    private fun init() {
        setUI()
        setListeners()
        attachObservers()
    }

    private fun setUI() {
        patientAdapter = PatientListAdapter(ArrayList())
        binding.rvPatients.layoutManager = LinearLayoutManager(this)
        binding.rvPatients.adapter = patientAdapter

        binding.ivSearchIcon.setOnClickListener {}
    }

    private fun setListeners() {
        binding.svSearchPatients.setOnQueryTextListener(object : SearchView.OnQueryTextListener {

            override fun onQueryTextChange(newText: String): Boolean {
                binding.ivSearchIcon.isPressed = newText.isNotEmpty()

                return true
            }

            override fun onQueryTextSubmit(query: String): Boolean {
                return true
            }
        })
    }

    private fun attachObservers() {
        viewModel.patientListResponse.observe(this, { patientListResponse ->
            when (patientListResponse.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    val patientList = patientListResponse.data
                    when {
                        patientList != null && patientList.size != 0 -> {
                            patientAdapter.addNewPatients(patientList)
                        }
                        else -> {
                            patientAdapter.clearPatients()
                        }
                    }

                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
            }
        })
    }

}
