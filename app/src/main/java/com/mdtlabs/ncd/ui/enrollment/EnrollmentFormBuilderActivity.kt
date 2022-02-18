package com.mdtlabs.ncd.ui.enrollment

import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import androidx.fragment.app.add
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.ActivityEnrollmentFormBuilderBinding
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.landing.LandingActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class EnrollmentFormBuilderActivity : BaseActivity() {

    lateinit var binding: ActivityEnrollmentFormBuilderBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEnrollmentFormBuilderBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            true,
            title = getString(R.string.enrollment),
            isBackVisible = true,
            isHomeVisible = true,
            callbackHome = {
                showOnBackPressedAlert()
            },
            callback = {
                onBackPressed()
            })
        if (savedInstanceState == null) {
            supportFragmentManager.commit {
                setReorderingAllowed(true)
                add<EnrollmentFormFragment>(binding.fragmentContainerView.id)
            }
        }
    }

    inline fun <reified fragment : Fragment> replaceFragmentInId(id: Int? = null) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace<fragment>(id ?: binding.fragmentContainerView.id)
        }
    }

    fun showOnBackPressedAlert(fragment: Fragment? = null) {
        showErrorDialogue(getString(R.string.exit_reason), isNegativeButtonNeed = true) {
            if (it)
                startAsNewActivity(
                    Intent(
                        this@EnrollmentFormBuilderActivity,
                        LandingActivity::class.java
                    )
                )
        }
    }
}