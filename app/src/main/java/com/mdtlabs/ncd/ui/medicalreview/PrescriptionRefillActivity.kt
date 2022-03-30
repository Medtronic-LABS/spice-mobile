package com.mdtlabs.ncd.ui.medicalreview

import android.os.Bundle
import com.mdtlabs.ncd.databinding.ActivityPrescriptionRefillBinding
import com.mdtlabs.ncd.ui.BaseActivity

class PrescriptionRefillActivity : BaseActivity() {

    lateinit var binding: ActivityPrescriptionRefillBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPrescriptionRefillBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true)
        initView()
    }

    private fun initView() {

    }
}