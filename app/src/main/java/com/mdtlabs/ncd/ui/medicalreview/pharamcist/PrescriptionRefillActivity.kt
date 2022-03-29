package com.mdtlabs.ncd.ui.medicalreview.pharamcist

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.fragment.app.replace
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.data.model.FillPrescriptionRequest
import com.mdtlabs.ncd.databinding.ActivityPrescriptionRefillBinding
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.medicalreview.pharamcist.viewmodel.PrescriptionRefillViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PrescriptionRefillActivity : BaseActivity(), View.OnClickListener {

    lateinit var binding: ActivityPrescriptionRefillBinding

    private val viewModel: PrescriptionRefillViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPrescriptionRefillBinding.inflate(layoutInflater)
        setMainContentView(binding.root, true)
        initView()
    }

    private fun initView() {
        SecuredPreference.getSelectedSiteEntity()?.let {
            viewModel.getPatientRefillMedicationList(
                FillPrescriptionRequest(
                    "621c85b4f2811300129dec0e",
                    it.tenantId
                )
            )
        }
        replaceFragmentInId<PrescriptionRefillFragment>(binding.prescriptionRefillFragment.id)
        binding.btnDone.setOnClickListener(this)
        binding.btnCancel.setOnClickListener(this)
    }


    private inline fun <reified fragment : Fragment> replaceFragmentInId(
        id: Int? = null,
        bundle: Bundle? = null,
        tag: String? = null
    ) {
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            replace<fragment>(id ?: binding.prescriptionRefillFragment.id, args = bundle, tag = tag)
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.btnDone -> {
                validateCountDifference()
            }
            R.id.btnCancel -> {
                finish()
            }
        }
    }

    private fun validateCountDifference() {
        viewModel.patientRefillMedicationList.value?.data?.let { list ->
            val differedList = list.filter { it.prescribed_days != it.prescription_filled_days }
            if (differedList.isNotEmpty()) {

            }
        } ?: kotlin.run {

        }
    }

}