package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.DialogBloodPressureBinding
import com.mdtlabs.ncd.databinding.DialogReviewStatusBinding
import com.mdtlabs.ncd.network.resource.ResourceState

class ReviewStatusDialog: DialogFragment(), View.OnClickListener {

    companion object {
        const val TAG = "ReviewStatusDialog"
        fun newInstance(): ReviewStatusDialog {
            return ReviewStatusDialog()
        }
    }

    private lateinit var binding: DialogReviewStatusBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogReviewStatusBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeView()
        attachListeners()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun initializeView() {
        isCancelable = false
        binding.ivClose.setOnClickListener(this)
        binding.btnDone.setOnClickListener(this)
    }

    private fun attachListeners() {

    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.ivClose -> {
                dismiss()
            }
            R.id.btnDone -> {
                dismiss()
            }
        }
    }
}