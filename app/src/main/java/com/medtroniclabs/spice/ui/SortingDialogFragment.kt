package com.medtroniclabs.spice.ui

import android.graphics.Color
import android.os.Bundle
import android.view.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.DialogFragment
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.databinding.FragmentSortingDialogBinding

class SortingDialogFragment() : DialogFragment(), View.OnClickListener {

    private lateinit var binding: FragmentSortingDialogBinding

    companion object {
        const val TAG = "SortingDialog"
        fun newInstance(): SortingDialogFragment {
            return SortingDialogFragment()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = FragmentSortingDialogBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setListeners()
    }

    private fun setListeners() {
        binding.rgSortCondition.setOnCheckedChangeListener { _, isChecked ->
            binding.btnReset.isEnabled = true

            when (isChecked) {

            }
        }
        binding.btnReset.safeClickListener(this)
        binding.labelHeader.ivClose.safeClickListener(this)
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onClick(view: View) {
        when (view.id)
        {
            binding.labelHeader.ivClose.id -> {
                dismiss()
            }

            R.id.btnReset -> {
                binding.rgSortCondition.clearCheck()
                binding.btnReset.isEnabled = false
            }
        }
    }
}