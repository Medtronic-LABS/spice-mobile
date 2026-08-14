package org.medtroniclabs.uhis.ui.followup

import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Typeface
import android.os.Bundle
import android.text.TextWatcher
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.viewModels
import androidx.core.content.res.ResourcesCompat
import androidx.core.widget.doOnTextChanged
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams.HH_VISIT_TAB
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams.MYFOLLOWUPPATIENTS
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams.REFERRED_TAB
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.startBackgroundOfflineSync
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.databinding.ActivityFollowUpMyPatientBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.model.followup.FollowUpSortOrder
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.followup.FollowUpDefinedParams.FU_TYPE_REFERRED
import org.medtroniclabs.uhis.ui.followup.adapter.FollowUpPatientListAdapter
import org.medtroniclabs.uhis.ui.followup.viewmodel.FollowUpViewModel
import timber.log.Timber

class FollowUpMyPatientActivity : BaseActivity() {
    private lateinit var binding: ActivityFollowUpMyPatientBinding
    private val viewModel: FollowUpViewModel by viewModels()

    private lateinit var textChange: TextWatcher

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFollowUpMyPatientBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            isToolbarVisible = true,
            title = if (CommonUtils.isCommunity()) {
                if (viewModel.isChcp) {
                    getString(R.string.tele_support)
                } else {
                    getString(R.string.my_patients)
                }
            } else {
                getString(R.string.search_patient)
            },
        )
        initView()
        initObserver()
        setTabLayout()
        setOrientation()
    }

    private fun attachTextWatcher() {
        textChange = binding.llExactSearch.etSearchTerm.doOnTextChanged { text, _, _, _ ->
            viewModel.onTextChange(text?.toString())
        }
    }

    private fun setOrientation() {
        val isTablet =
            resources.getBoolean(R.bool.isLargeTablet) || resources.getBoolean(R.bool.isTablet)
        requestedOrientation = if (isTablet && CommonUtils.isNonCommunity()) {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.setUserJourney(MYFOLLOWUPPATIENTS)
    }

    private fun setTabLayout() {
        // For CHCP only referred tab is needed for tele support,
        // hence keeping count to 1
        binding.viewPager.adapter = FollowUpPatientListAdapter(
            supportFragmentManager,
            lifecycle,
            if (viewModel.isChcp) {
                1
            } else {
                2
            },
        )
        TabLayoutMediator(binding.llExactSearch.tabLayout, binding.viewPager) { tab, position ->
            when (position) {
                0 -> tab.text = if (viewModel.isChcp) getString(R.string.referred) else getString(R.string.scheduled_visit)
                1 -> tab.text = getString(R.string.referred)
            }
        }.attach()
        // For CHCP since there will be only 1 tab, hide tab layout
        if (viewModel.isChcp) {
            binding.llExactSearch.tabLayout.gone()
        } else {
            binding.llExactSearch.tabLayout.visible()
        }

        binding.llExactSearch.tabLayout
            .getTabAt(0)
            ?.view
            ?.setBackgroundResource(R.drawable.left_mh_view_selector)
        binding.llExactSearch.tabLayout
            .getTabAt(1)
            ?.view
            ?.setBackgroundResource(R.drawable.mental_health_button_bg)

        binding.llExactSearch.tabLayout.addOnTabSelectedListener(object :
            TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                tab?.let {
                    viewModel.updateFollowUpFilter(
                        pageType = it.position,
                        selectedShashthyaShebikas = listOf(),
                        selectedUnions = listOf(),
                        selectedVillages = listOf(),
                        selectedDateRange = listOf(),
                        selectedReferralReasons = listOf(),
                        ncdSelectedReason = listOf(),
                        ncdSelectedReferralTo = listOf(),
                        fromDate = "",
                        toDate = "",
                        remainingAttempt = listOf(),
                        callStatus = listOf(),
                        cvdRisk = listOf(),
                        riskStatus = listOf(),
                        daysSinceLastCall = listOf(),
                    )
                    viewModel.clearSubVillages()
                    binding.viewPager.currentItem = it.position
                    val tabName = viewModel.getFollowUpType(it.position)
                    if (tabName == FU_TYPE_REFERRED) {
                        binding.llFilter.btnSort.visible()
                    } else {
                        binding.llFilter.btnSort.gone()
                    }
                    getUserJourney(it.position)?.let { userJourney ->
                        viewModel.setUserJourney(userJourney)
                    }
                    setTabTypeface(
                        it,
                        ResourcesCompat.getFont(applicationContext, R.font.inter_bold),
                    )
                }
            }

            override fun onTabUnselected(tab: TabLayout.Tab?) {
                setTabTypeface(tab, ResourcesCompat.getFont(applicationContext, R.font.inter_regular))
            }

            override fun onTabReselected(tab: TabLayout.Tab?) {
                // No action needed
            }
        })

        binding.llExactSearch.tabLayout.getTabAt(0)?.let {
            getUserJourney(0)?.let { userJourney -> viewModel.setUserJourney(userJourney) }
            setTabTypeface(it, ResourcesCompat.getFont(applicationContext, R.font.inter_bold))
        }
        // Since there is only referred tab,
        // we are making sorting button visible by default
        if (viewModel.isChcp) {
            binding.llFilter.btnSort.visible()
        }
    }

    private fun getUserJourney(position: Int): String? =
        when (position) {
            0 -> if (viewModel.isChcp) REFERRED_TAB else HH_VISIT_TAB
            1 -> REFERRED_TAB
            else -> null
        }

    private fun initView() {
        with(binding) {
            llFilter.btnSort.text = getString(R.string.sort)
            llFilter.btnFilter.safeClickListener {
                FollowUpFilterBottomSheetDialogFragment
                    .newInstance()
                    .show(supportFragmentManager, FollowUpFilterBottomSheetDialogFragment.TAG)
            }
            llFilter.btnSort.safeClickListener {
                handleFollowUpSortClick()
            }
            llExactSearch.btnSearch.gone()
            tvHPatientCount.text = ""
            attachTextWatcher()
        }
    }

    private fun initObserver() {
        viewModel.followUpPatientListLiveData.observe(this) {
            binding.tvHPatientCount.text = getString(R.string.patient_count, CommonUtils.formatCountForCurrentLocale(it.size))
        }

        viewModel.getFilterDataLiveData().observe(this) {
            var count = 0
            if (!it.selectedShashtyaShebikas.isNullOrEmpty()) {
                count++
            }
            if (!it.selectedVillages.isNullOrEmpty()) {
                count++
            }
            if (!it.selectedDateRange.isNullOrEmpty()) {
                count++
            }
            if (!it.selectedReferralReasons.isNullOrEmpty()) {
                count++
            }
            if (!it.ncdSelectedReasons.isNullOrEmpty()) {
                count++
            }
            if (!it.ncdSelectedReferralTo.isNullOrEmpty()) {
                count++
            }
            if (it.type == FU_TYPE_REFERRED) {
                if (!it.selectedUnions.isNullOrEmpty()) {
                    count++
                }
                if (!it.remainingAttempt.isNullOrEmpty()) {
                    count++
                }
                if (!it.callStatus.isNullOrEmpty()) {
                    count++
                }
                if (!it.cvdRisk.isNullOrEmpty()) {
                    count++
                }
                if (!it.riskStatus.isNullOrEmpty()) {
                    count++
                }
                if (!it.daysSinceLastCall.isNullOrEmpty()) {
                    count++
                }
            }

            with(binding.llFilter) {
                if (count > 0) {
                    btnFilter.text = getString(R.string.filter_count, CommonUtils.formatCountForCurrentLocale(count))
                } else {
                    btnFilter.text = getString(R.string.filter)
                }
                val sortCount = if (it.sortOrder == FollowUpSortOrder.DEFAULT) 0 else 1
                btnSort.text = if (sortCount > 0) {
                    getString(R.string.sort_count, CommonUtils.formatCountForCurrentLocale(sortCount))
                } else {
                    getString(R.string.sort)
                }
            }
        }

        viewModel.addCallHistoryLiveData.observe(this) {
            when (it.state) {
                ResourceState.LOADING -> {
                    Timber.i("Saving followup call history in progress")
                }

                ResourceState.SUCCESS -> {
                    if (it.data == true) {
                        startBackgroundOfflineSync()
                    }
                }

                ResourceState.ERROR -> {
                    Timber.w("Something went wrong while saving followup call history")
                }
            }
        }
    }

    private fun setTabTypeface(
        tab: TabLayout.Tab?,
        typeface: Typeface?,
    ) {
        val count = tab?.view?.childCount ?: 0
        for (i in 0 until count) {
            val tabViewChild = tab?.view?.getChildAt(i)
            if (tabViewChild != null && tabViewChild is TextView) {
                tabViewChild.typeface = typeface
            }
        }
    }

    private fun handleFollowUpSortClick() {
        val existingFragment =
            supportFragmentManager.findFragmentByTag(FollowUpSortDialogFragment.TAG) as? FollowUpSortDialogFragment
        if (existingFragment == null) {
            FollowUpSortDialogFragment
                .newInstance()
                .show(supportFragmentManager, FollowUpSortDialogFragment.TAG)
        } else {
            existingFragment.show(supportFragmentManager, FollowUpSortDialogFragment.TAG)
        }
    }

    override fun attachBaseContext(newBase: Context?) {
        super.attachBaseContext(newBase)
        setOrientation()
    }
}
