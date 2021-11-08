package com.mdtlabs.ncd.ui.formsupport

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.AppConstants
import com.mdtlabs.ncd.databinding.ActivityTimerBinding
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.formsupport.viewmodel.SpinnerSelectionViewmodel
import com.mdtlabs.ncd.ui.formsupport.viewmodel.TimerScreenViewModel

class TimerActivity : BaseActivity(), View.OnClickListener {

    private lateinit var binding: ActivityTimerBinding

    private val viewModel: TimerScreenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTimerBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        getIntentValues()
        initializeTimerScreenViews()
    }

    private fun getIntentValues() {
        viewModel.elementId = intent.getStringExtra(AppConstants.INTENT_ID)
    }

    private fun initializeTimerScreenViews() {
        binding.tvSkip.setOnClickListener(this)
    }

    override fun onBackPressed() {

    }

    override fun onClick(view: View?) {
        when(view?.id) {
            R.id.tvSkip -> {
                val intent = Intent()
                intent.putExtra(AppConstants.INTENT_ID, viewModel.elementId)
                setResult(Activity.RESULT_OK, intent)
                finish()
            }
        }
    }


}