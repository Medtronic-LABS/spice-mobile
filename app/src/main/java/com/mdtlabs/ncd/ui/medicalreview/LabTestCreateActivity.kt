package com.mdtlabs.ncd.ui.medicalreview

import android.os.Bundle
import android.view.View
import androidx.core.widget.addTextChangedListener
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.ActivityInvestigationBinding
import com.mdtlabs.ncd.ui.BaseActivity

class LabTestCreateActivity : BaseActivity(), View.OnClickListener {

    private lateinit var binding : ActivityInvestigationBinding
    private val labTestCreateAdapter = LabTestCreateAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInvestigationBinding.inflate(layoutInflater)
        setMainContentView(binding.root, isToolbarVisible = true, getString(R.string.investigation))
        initializeView()
        attachObservers()
        loadViews()
    }

    private fun loadViews() {

        val mArray = arrayListOf("Blood Count", "Bone Density", "Biopsy")
        val myAdapter = AutoCompleteAdapter(this)
        myAdapter.setData(mArray)
        binding.llSearch.etSearch.setAdapter(myAdapter)
    }


    private fun attachObservers() {

        binding.llSearch.btnAdd.setOnClickListener(this)

        binding.llSearch.etSearch.setOnItemClickListener { adapterView, view, i, l ->
            binding.llSearch.btnAdd.isEnabled = true
        }

        binding.llSearch.etSearch.threshold = 1
        
        binding.llSearch.etSearch.addTextChangedListener {

            it.isNullOrEmpty().let { isEmpty ->
                binding.llSearch.btnAdd.isEnabled = !isEmpty
            }
        }

    }

    private fun initializeView() {

        binding.rvTestList?.layoutManager = LinearLayoutManager(binding.rvTestList?.context ?: this)
        binding.rvTestList?.adapter = labTestCreateAdapter
        hideRecyclerView()
    }

    override fun onClick(mView: View?) {

        when(mView)
        {
            binding.llSearch.btnAdd -> {
                binding.llSearch.btnAdd.isEnabled = false
                binding.llSearch.etSearch.text?.toString()?.let {
                    if(it.isNotEmpty())
                    {
                        showRecyclerView()
                        binding.llSearch.etSearch.setText("")
                        labTestCreateAdapter.setData()
                    }
                }
            }
        }
    }

    private fun showRecyclerView() {
        binding.rvTestList?.visibility = View.VISIBLE
        binding.tvNoData?.visibility = View.GONE
    }
    private fun hideRecyclerView() {
        binding.rvTestList?.visibility = View.GONE
        binding.tvNoData?.visibility = View.VISIBLE
    }
}