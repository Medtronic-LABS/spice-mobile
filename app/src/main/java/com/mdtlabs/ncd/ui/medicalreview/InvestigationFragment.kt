package com.mdtlabs.ncd.ui.medicalreview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.flexbox.FlexboxLayoutManager
import com.mdtlabs.ncd.databinding.FragmentInvestigationBinding
import com.mdtlabs.ncd.ui.BaseFragment

class InvestigationFragment: BaseFragment() {

    private lateinit var binding: FragmentInvestigationBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentInvestigationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setAdapterViews(getInvestigationList())
    }

    // TODO("Need to replace static data later.")
    private fun getInvestigationList(): List<String> {
        return arrayListOf(
            "Glucose tolerance - 125 mg/dL",
            "Ultrasound - Not Tested Yet")
    }

    private fun setAdapterViews(menuList: List<String>) {
        val layoutManager = FlexboxLayoutManager(context)
        binding.rvInvestigation.layoutManager = layoutManager
        binding.rvInvestigation.adapter = BulletPointsAdapter(menuList)
    }
}