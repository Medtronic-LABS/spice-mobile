package com.medtroniclabs.spice.formgeneration.formsupport

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.IntentConstants.INTENT_ID
import com.medtroniclabs.spice.databinding.ActivityTimerBinding
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.formgeneration.formsupport.viewmodel.TimerScreenViewModel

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
        viewModel.elementId = intent.getStringExtra(INTENT_ID)
    }

    private fun initializeTimerScreenViews() {
        binding.tvSkip.safeClickListener(this)
    }

    override fun onBackPressed() {

    }

    override fun onClick(view: View?) {
        when(view?.id) {
            R.id.tvSkip -> {
                val intent = Intent()
                intent.putExtra(INTENT_ID, viewModel.elementId)
                setResult(Activity.RESULT_OK, intent)
                finish()
            }
        }
    }


}