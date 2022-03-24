package com.mdtlabs.ncd.ui.medicalreview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import com.google.android.flexbox.FlexboxLayoutManager
import com.mdtlabs.ncd.databinding.FragmentPrescriptionBinding
import com.mdtlabs.ncd.ui.BaseFragment

class PrescriptionFragment: BaseFragment() {

    private lateinit var binding: FragmentPrescriptionBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentPrescriptionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setAdapterViews(getPrescriptionList())
    }

    // TODO("Need to replace static data later.")
    private fun getPrescriptionList(): List<String> {
        return arrayListOf(
            "Glibenclamide - Oral / 10 mg / TDS / 30 days / After Breakfast and Dinner",
            "Morphine - Oral / 50 mg / PRN / 5 days / After Breakfast")
    }

    private fun setAdapterViews(menuList: List<String>) {
        val layoutManager = FlexboxLayoutManager(context)
        binding.rvPrescription.layoutManager = layoutManager
       // binding.rvPrescription.adapter = BulletPointsAdapter(menuList)
    }

}