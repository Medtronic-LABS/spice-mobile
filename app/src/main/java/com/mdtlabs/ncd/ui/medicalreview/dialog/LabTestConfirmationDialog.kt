package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import com.mdtlabs.ncd.databinding.FragmentLabTestConfirmationDialogBinding

class LabTestConfirmationDialog : DialogFragment() {

    private lateinit var binding: FragmentLabTestConfirmationDialogBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        arguments?.let { }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentLabTestConfirmationDialogBinding.inflate(inflater,container,false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeViews()
        setListeners()
    }

    private fun setListeners() {

    }

    private fun initializeViews() {

    }

    companion object {

        @JvmStatic
        fun newInstance() {

        }
    }
}