package com.mdtlabs.ncd.ui.home

import android.os.Bundle
import com.mdtlabs.ncd.databinding.ActivityHomeScreenBinding
import com.mdtlabs.ncd.ui.BaseActivity

class HomeScreenActivity : BaseActivity() {

    lateinit var binding: ActivityHomeScreenBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeScreenBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
    }



}