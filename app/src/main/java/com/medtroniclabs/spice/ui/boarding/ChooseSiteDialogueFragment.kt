package com.medtroniclabs.spice.ui.boarding

import android.content.Context
import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.IntentConstants.IntentSelectedSite
import com.medtroniclabs.spice.common.IntentConstants.IntentSiteList
import com.medtroniclabs.spice.databinding.FragmentChooseSiteBinding
import com.medtroniclabs.spice.db.tables.SiteEntity
import com.medtroniclabs.spice.ui.boarding.adapter.SiteAdapter
import com.medtroniclabs.spice.ui.boarding.listener.SiteSelectionListener
import com.medtroniclabs.spice.ui.customviews.DividerNCDItemDecoration

class ChooseSiteDialogueFragment : DialogFragment(),
    View.OnClickListener {

    private var siteSelected: SiteEntity? = null
    var listener: SiteSelectionListener? = null
    lateinit var binding: FragmentChooseSiteBinding

    companion object {
        const val TAG = "ChooseSiteDialog"
        fun newInstance(
            siteList: ArrayList<SiteEntity>,
            siteSelected: SiteEntity? = null
        ): ChooseSiteDialogueFragment {
            val args = Bundle()
            args.putSerializable(IntentSiteList, siteList)
            args.putSerializable(IntentSelectedSite, siteSelected)
            val fragment = ChooseSiteDialogueFragment()
            fragment.arguments = args
            return fragment
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        try {
            if (context is SiteSelectionListener)
                listener = context
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isCancelable = false
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentChooseSiteBinding.inflate(inflater, container, false)

        binding.btnConfirm.safeClickListener(this)
        binding.btnCancel.safeClickListener(this)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        arguments?.let { arguments ->
            if (arguments.containsKey(IntentSiteList)) {
                if (arguments.containsKey(IntentSelectedSite)) {
                    siteSelected = arguments.getSerializable(IntentSelectedSite) as SiteEntity?
                }
                initializeSiteList(arguments, siteSelected)
            }
        }
    }
    

    private fun initializeSiteList(arguments: Bundle, selectedSiteEntity: SiteEntity?) {
        val list = arguments.getSerializable(IntentSiteList) as ArrayList<SiteEntity>?
        list?.let { setAdapter(it, selectedSiteEntity) }
    }

    private fun setAdapter(siteList: ArrayList<SiteEntity>, selectedSiteEntity: SiteEntity?) {
        binding.rvSiteList.layoutManager = LinearLayoutManager(binding.root.context)
        binding.rvSiteList.addItemDecoration(
            DividerNCDItemDecoration(activity, R.drawable.divider)
        )
        binding.rvSiteList.adapter = SiteAdapter(siteList, selectedSiteEntity) { siteEntity ->
            enableConfirm(siteEntity)
        }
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
            R.id.btnCancel -> {
                listener?.onCancelButtonSelected()
                dismiss()
            }
            R.id.btnConfirm -> {
                siteSelected?.let {
                    listener?.onSiteSelected(it)
                }
                dismiss()
            }
        }
    }

    private fun enableConfirm(siteEntity: SiteEntity) {
        siteSelected = siteEntity
        binding.btnConfirm.isEnabled = true
    }

}