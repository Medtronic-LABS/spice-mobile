package com.mdtlabs.ncd.ui.medicalreview

import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.PopupMenu
import androidx.fragment.app.Fragment
import com.mdtlabs.ncd.databinding.FragmentMedicalReviewHistoryBinding

class MedicalReviewHistoryFragment : Fragment(), View.OnClickListener,
    PopupMenu.OnMenuItemClickListener, PopupMenu.OnDismissListener {
    private lateinit var binding: FragmentMedicalReviewHistoryBinding
    private lateinit var popUpMenuDates: PopupMenu
    private var menuItemMap = HashMap<Int, Any>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentMedicalReviewHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setListeners()
        loadDatesList()
    }

    private fun setListeners() {
        binding.ivChoose.setOnClickListener(this)
        binding.ivNext.setOnClickListener(this)
        binding.ivPrevious.setOnClickListener(this)
    }

    private fun loadDatesList() {
        val list = arrayListOf<String>()
        popUpMenuDates = PopupMenu(requireContext(), binding.ivChoose)
        list.forEach {
            val subMenu = popUpMenuDates.menu.add(it)
            subMenu?.let { menu ->
                menuItemMap[menu.itemId] = it
            }
        }
    }

    companion object {

        @JvmStatic
        fun newInstance(param1: String, param2: String) =
            MedicalReviewHistoryFragment().apply {
                arguments = Bundle().apply {}
            }
    }

    override fun onClick(mView: View?) {
        when (mView) {
            binding.ivChoose -> {
                showDatesMenu()
            }
        }
    }

    private fun showDatesMenu() {
        if (!::popUpMenuDates.isInitialized)
            loadDatesList()

        if(popUpMenuDates.menu.size() > 0)
            popUpMenuDates.show()
    }

    override fun onMenuItemClick(item: MenuItem?): Boolean {

        if(menuItemMap.containsKey(item?.itemId))
        {
        }
        return true
    }

    override fun onDismiss(menu: PopupMenu?) {
    }
}