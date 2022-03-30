package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.content.Intent
import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.DialogReviewStatusBinding
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.landing.LandingActivity

class ReviewStatusDialog : DialogFragment(), View.OnClickListener {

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
            WindowManager.LayoutParams.WRAP_CONTENT,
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
            R.id.ivClose,
            R.id.btnDone -> {
                dismiss()
                if (requireActivity() is BaseActivity) {
                    (requireActivity() as BaseActivity).startAsNewActivity(
                        Intent(
                            requireContext(),
                            LandingActivity::class.java
                        )
                    )
                }
            }
        }
    }
}