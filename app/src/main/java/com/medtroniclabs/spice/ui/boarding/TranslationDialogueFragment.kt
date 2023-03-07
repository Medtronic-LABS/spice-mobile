package com.medtroniclabs.spice.ui.screening

import android.os.Bundle
import android.view.*
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.customGetSerializable
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.IntentConstants.CulturesList
import com.medtroniclabs.spice.common.IntentConstants.SelectedCuture
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.CultureLocaleModel
import com.medtroniclabs.spice.databinding.ActivityTranslationBinding
import com.medtroniclabs.spice.db.tables.CulturesEntity
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.landing.LandingViewModel
import com.medtroniclabs.spice.ui.screening.adapter.TranslationAdapter
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class TranslationDialogueFragment(): DialogFragment(),
    View.OnClickListener {

    private var selectedCultureId: Long? = null
    lateinit var binding : ActivityTranslationBinding
    private val viewModel: LandingViewModel by activityViewModels()

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    companion object {
        const val TAG = "TranslateDialog"
        fun newInstance(
            culturesList: ArrayList<CulturesEntity>
        ): TranslationDialogueFragment {
            val args = Bundle()
            args.putSerializable(CulturesList, culturesList)
            val fragment = TranslationDialogueFragment()
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        binding = ActivityTranslationBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeView()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    private fun initializeView() {
        arguments?.let { args->
                initializeDialogue(args, SecuredPreference.getUserLocale())
        }
        binding.labelHeader.ivClose.safeClickListener(this)
        binding.btnCancel.safeClickListener(this)
        binding.btnConfirm.safeClickListener(this)
    }

    private fun initializeDialogue(arguments: Bundle, cultureSelected: Long?) {
        val list = arguments.customGetSerializable(CulturesList) as ArrayList<CulturesEntity>?
        list?.let { initializeAdapter(it, cultureSelected) }
    }

    private fun initializeAdapter(langList: ArrayList<CulturesEntity>, cultureSelected: Long?) {
        binding.rvLanguageList.layoutManager =
            LinearLayoutManager(binding.rvLanguageList.context)
        binding.rvLanguageList.adapter = TranslationAdapter(langList, cultureSelected, object : TranslationAdapter.OnItemClickListener{
            override fun onItemClick(selectedCulture: CulturesEntity) {
                selectedCultureId = selectedCulture.id
            }
        })
    }

    private fun updateUserLocale(selectedCultureId: Long?) {
        selectedCultureId?.let { id ->
            viewModel.cultureLocaleUpdate(
                CultureLocaleModel(
                    SecuredPreference.getUserId(),
                    id
                )
            )
        }
    }

    override fun onClick(view: View) {
        when(view.id)
        {
            binding.labelHeader.ivClose.id , binding.btnCancel.id->{
                dismiss()
            }

            binding.btnConfirm.id -> {
                if (connectivityManager.isNetworkAvailable()) {
                    updateUserLocale(selectedCultureId)
                    dismiss()
                } else {
                    (activity as BaseActivity).showErrorDialogue(
                        getString(R.string.error),
                        UIConstants.noInternetMessage,
                        isNegativeButtonNeed = false,
                    ) {}
                }
            }
        }
    }
}