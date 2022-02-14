package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.DialogBloodPressureBinding
import com.mdtlabs.ncd.ui.customviews.DividerNCDItemDecoration
import com.mdtlabs.ncd.ui.medicalreview.model.BPResponse

class BPDialog: DialogFragment(), View.OnClickListener {

    lateinit var binding: DialogBloodPressureBinding

    companion object {
        const val TAG = "BPDialog"
        fun newInstance(): BPDialog {
            return BPDialog()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogBloodPressureBinding.inflate(inflater, container, false)
        binding.ivClose.setOnClickListener(this)
        binding.btnDone.setOnClickListener(this)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setAdapter(getBPList())
    }

    // <!-- TODO: Need to replace this static data. -->
    private fun getBPList(): ArrayList<BPResponse> {
        return arrayListOf(
            BPResponse("15 Nov, 2021", "120 / 90", "93"),
            BPResponse("18 Oct, 2021", "132 / 84", "100"),
            BPResponse("17 Sep, 2021", "120 / 90", "96")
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

    private fun setAdapter(BPList: ArrayList<BPResponse>) {
        binding.rvBPList.layoutManager = LinearLayoutManager(binding.root.context)
        binding.rvBPList.addItemDecoration(
            DividerNCDItemDecoration(activity, R.drawable.divider)
        )
        binding.rvBPList.adapter = BPAdapter(BPList)
    }
}
