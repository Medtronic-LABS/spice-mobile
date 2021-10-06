package com.mdtlabs.ncd.ui.formsupport

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.viewModels
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.common.AppConstants.INTENT_SPINNER_ID
import com.mdtlabs.ncd.common.AppConstants.INTENT_SPINNER_ITEMS
import com.mdtlabs.ncd.common.AppConstants.INTENT_SPINNER_SELECTED_ITEM
import com.mdtlabs.ncd.databinding.ActivitySpinnerSelectionBinding
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.formsupport.adapter.SpinnerSelectionAdapter
import com.mdtlabs.ncd.ui.formsupport.listener.SpinnerListener
import com.mdtlabs.ncd.ui.formsupport.viewmodel.SpinnerSelectionViewmodel


class SpinnerSelectionActivity : BaseActivity(), SpinnerListener {

    private lateinit var binding: ActivitySpinnerSelectionBinding

    private val viewModel: SpinnerSelectionViewmodel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySpinnerSelectionBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        getIntentValues()
    }

    override fun onResume() {
        super.onResume()
        initializeLoadValues()
    }

    private fun initializeLoadValues() {
        binding.rvSpinner.layoutManager = LinearLayoutManager(binding.rvSpinner.context)
        binding.rvSpinner.itemAnimator = DefaultItemAnimator()
        binding.rvSpinner.adapter = SpinnerSelectionAdapter(viewModel.itemList, this)
    }

    @SuppressWarnings("unchecked")
    private fun getIntentValues() {
        viewModel.spinnerElementId = intent.getStringExtra(INTENT_SPINNER_ID)
        viewModel.itemList =
            intent.getSerializableExtra(INTENT_SPINNER_ITEMS) as ArrayList<Map<String, Any>>
    }

    override fun onSpinnerItemSelected(item: Map<String, Any>) {
        val intent = Intent()
        val list = ArrayList<Map<String, Any>>()
        list.add(item)
        intent.putExtra(INTENT_SPINNER_SELECTED_ITEM, list)
        intent.putExtra(INTENT_SPINNER_ID, viewModel.spinnerElementId)
        setResult(Activity.RESULT_OK, intent)
        finish()
    }


}