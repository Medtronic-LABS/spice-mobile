package com.mdtlabs.ncd.ui.boarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.IntentConstants.IntentSelectedSite
import com.mdtlabs.ncd.common.IntentConstants.IntentSiteList
import com.mdtlabs.ncd.databinding.FragmentChooseSiteBinding
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.ui.boarding.adapter.SiteAdapter
import com.mdtlabs.ncd.ui.boarding.listener.SiteSelectionListener
import com.mdtlabs.ncd.ui.customviews.DividerNCDItemDecoration


class ChooseSiteDialogueFragment(val listener: SiteSelectionListener) : DialogFragment(),
    View.OnClickListener {

    lateinit var binding: FragmentChooseSiteBinding

    companion object {
        const val TAG = "ChooseSiteDialog"
        fun newInstance(
            siteList: ArrayList<SiteEntity>,
            selectedSiteEntity: SiteEntity? = null,
            listener: SiteSelectionListener
        ): ChooseSiteDialogueFragment {
            val args = Bundle()
            args.putSerializable(
                IntentSiteList,
                siteList
            )
            args.putSerializable(IntentSelectedSite, selectedSiteEntity)
            val fragment = ChooseSiteDialogueFragment(listener)
            fragment.arguments = args
            return fragment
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
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.ivClose.setOnClickListener(this)
        arguments?.let { arguments ->
            if (arguments.containsKey(IntentSiteList)) {
                var selectedSiteEntity: SiteEntity? = null
                if (arguments.containsKey(IntentSelectedSite)) {
                    selectedSiteEntity =
                        arguments.getSerializable(IntentSelectedSite) as SiteEntity?
                }
                showHideClose(selectedSiteEntity)
                initializeSiteList(arguments, selectedSiteEntity)
            }
        }

    }

    private fun initializeSiteList(arguments: Bundle, selectedSiteEntity: SiteEntity?) {
        val list = arguments.getSerializable(IntentSiteList) as ArrayList<SiteEntity>?
        list?.let {
            setAdapter(it, selectedSiteEntity,listener)
        }
    }

    private fun showHideClose(selectedSiteEntity: SiteEntity?) {
        if (selectedSiteEntity != null) {
            binding.ivClose.visibility = View.VISIBLE
        } else {
            binding.ivClose.visibility = View.INVISIBLE
        }
    }

    private fun setAdapter(
        siteList: ArrayList<SiteEntity>,
        selectedSiteEntity: SiteEntity?,
        listener: SiteSelectionListener
    ) {
        binding.rvSiteList.layoutManager = LinearLayoutManager(binding.root.context)
        binding.rvSiteList.addItemDecoration(
            DividerNCDItemDecoration(activity, R.drawable.divider)
        )
        binding.rvSiteList.adapter = SiteAdapter(siteList, selectedSiteEntity,listener)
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
        }
    }


}