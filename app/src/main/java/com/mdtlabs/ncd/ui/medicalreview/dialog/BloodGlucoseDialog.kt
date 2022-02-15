package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.DialogBloodGlucoseBinding
import com.mdtlabs.ncd.ui.customviews.DividerNCDItemDecoration
import com.mdtlabs.ncd.ui.medicalreview.model.BloodGlucose

class BloodGlucoseDialog: DialogFragment(), View.OnClickListener {

    lateinit var binding: DialogBloodGlucoseBinding

    companion object {
        const val TAG = "BloodGlucoseDialog"
        fun newInstance(): BloodGlucoseDialog {
            return BloodGlucoseDialog()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogBloodGlucoseBinding.inflate(inflater, container, false)
        binding.ivClose.setOnClickListener(this)
        binding.btnDone.setOnClickListener(this)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setAdapter(getBloodGlucoseList())
    }

    // <!-- TODO: Need to replace this static data. -->
    private fun getBloodGlucoseList(): ArrayList<BloodGlucose> {
        return arrayListOf(
            BloodGlucose("15 Nov, 2021", "7.5", "-", "-"),
            BloodGlucose("18 Oct, 2021", "7.7", "-", "-"),
            BloodGlucose("17 Sep, 2021", "-", "5.2", "5.8")
        )
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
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

    private fun setAdapter(list: ArrayList<BloodGlucose>) {
        binding.rvBloodGlucose.layoutManager = LinearLayoutManager(binding.root.context)
        binding.rvBloodGlucose.addItemDecoration(
            DividerNCDItemDecoration(activity, R.drawable.divider)
        )
        binding.rvBloodGlucose.adapter = BloodGlucoseAdapter(list)
    }
}