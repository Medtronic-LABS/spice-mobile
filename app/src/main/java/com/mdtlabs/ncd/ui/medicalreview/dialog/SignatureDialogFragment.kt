package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import com.mdtlabs.ncd.databinding.FragmentDialogSignatureBinding
import com.mdtlabs.ncd.ui.medicalreview.SignatureListener

class SignatureDialogFragment(private val signatureListener: SignatureListener) : DialogFragment(),
    View.OnClickListener {

    private lateinit var binding: FragmentDialogSignatureBinding

    companion object {
        const val TAG = "SignatureDialogFragment"
        fun newInstance(signatureListener: SignatureListener): SignatureDialogFragment {
            return SignatureDialogFragment(signatureListener)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentDialogSignatureBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeView()
        setListeners()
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
    }

    private fun setListeners() {
        binding.btnClearSign.setOnClickListener(this)
        binding.ivClose.setOnClickListener(this)
        binding.btnCancel.setOnClickListener(this)
        binding.btnConfirm.setOnClickListener(this)
    }

    override fun onClick(view: View) {
        when (view.id) {
            binding.btnClearSign.id -> binding.signatureView.clear()
            binding.btnCancel.id -> dismiss()
            binding.ivClose.id -> dismiss()
            binding.btnConfirm.id -> {
                signatureListener.applySignature(binding.signatureView.getSignatureBitmap())
                dismiss()
            }
        }
    }
}