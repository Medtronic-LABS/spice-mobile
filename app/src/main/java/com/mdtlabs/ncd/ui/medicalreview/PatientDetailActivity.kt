package com.mdtlabs.ncd.ui.medicalreview

import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.fragment.app.add
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.ActivityPatientDetailBinding
import com.mdtlabs.ncd.ui.BaseActivity

class PatientDetailActivity : BaseActivity() {

    lateinit var binding: ActivityPatientDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPatientDetailBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            true,
            title = getString(R.string.patient_detail),
            isBackVisible = true,
            isHomeVisible = false,
            callback = {
                onBackPressed()
            })
        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                setReorderingAllowed(true)
                add<MedicalReviewHistoryFragment>(binding.fragmentContainerView.id)
            }
        }
    }


    inline fun <reified fragment : Fragment> replaceFragmentInId(id: Int? = null) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace<fragment>(id ?: binding.fragmentContainerView.id)
        }
    }
}