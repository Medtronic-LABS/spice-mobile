package com.mdtlabs.ncd.ui.medicalreview

import android.content.Intent
import android.os.Bundle
import android.view.View
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.ActivitySearchPatientBinding
import com.mdtlabs.ncd.ui.BaseActivity

class SearchPatientActivity : BaseActivity(), View.OnClickListener {

    lateinit var binding: ActivitySearchPatientBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySearchPatientBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true, getString(R.string.search_patient))
        initView()
    }

    private fun initView() {
        binding.cardPatient.setOnClickListener(this)
    }

    override fun onClick(view: View?) {
        when(view?.id){
          R.id.cardPatient -> {
            startActivity(Intent(this@SearchPatientActivity,TreatmentPlanActivity::class.java))
          }
        }
    }
}