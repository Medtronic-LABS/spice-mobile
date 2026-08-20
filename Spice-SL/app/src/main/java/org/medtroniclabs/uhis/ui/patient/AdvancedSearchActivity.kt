package org.medtroniclabs.uhis.ui.patient

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.TextView
import androidx.activity.viewModels
import androidx.viewpager2.widget.ViewPager2
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.showToast
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.databinding.ActivityAdvancedSearchBinding
import org.medtroniclabs.uhis.databinding.ActivityAdvancedSearchMobileBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.SignedNumberDialog
import org.medtroniclabs.uhis.ui.patient.adapter.PatientsPagerAdapter
import org.medtroniclabs.uhis.ui.patient.viewmodel.PatientListViewModel
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams as ConfigDefinedParams

open class AdvancedSearchActivity : BaseActivity() {
    private lateinit var binding: Any // Will be ActivityAdvancedSearchBinding or ActivityAdvancedSearchMobileBinding
    private val patientListViewModel: PatientListViewModel by viewModels()

    private val tvTabs = mutableListOf<TextView>()
    private lateinit var viewPager: ViewPager2
    private lateinit var switchTabLayout: View

    private val tabs by lazy(LazyThreadSafetyMode.NONE) {
        buildTabs()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val isMobilePortrait = !resources.getBoolean(R.bool.isTablet) &&
            resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT

        if (isMobilePortrait) {
            val mobileBinding = ActivityAdvancedSearchMobileBinding.inflate(layoutInflater)
            binding = mobileBinding
            viewPager = mobileBinding.viewPager
            switchTabLayout = mobileBinding.switchTabLayout.root
            setMainContentView(
                mobileBinding.root,
                title = getString(R.string.search_patient),
                isToolbarVisible = true,
                homeAndBackVisibility = Pair(true, true),
            )
        } else {
            val normalBinding = ActivityAdvancedSearchBinding.inflate(layoutInflater)
            binding = normalBinding
            viewPager = normalBinding.viewPager
            switchTabLayout = normalBinding.switchTabLayout.root
            setMainContentView(
                normalBinding.root,
                title = getString(R.string.search_patient),
                isToolbarVisible = true,
                homeAndBackVisibility = Pair(true, true),
            )
        }

        getIntentValues()
        initViews()
        setPager()
        setListeners()
    }

    private fun setListeners() {
        if (patientListViewModel.isNonProdEnv()) {
            getTitleToolbar().setOnLongClickListener {
                SignedNumberDialog.show(this, patientListViewModel.patientVisitCreateDaysMagnitude) {
                    patientListViewModel.patientVisitCreateDaysMagnitude = it
                    showToast("Patient visit create magnitude : ${patientListViewModel.patientVisitCreateDaysMagnitude}")
                }
                true
            }
        }
    }

    private fun getIntentValues() {
        patientListViewModel.origin = intent.getStringExtra(DefinedParams.ORIGIN) ?: ""
    }

    @SuppressLint("SourceLockedOrientationActivity")
    private fun initViews() {
        tvTabs.clear()
        val tabIds = buildList {
            add(R.id.tvTabStart)
            add(R.id.tvTabSecond)
            add(R.id.tvTabMiddle)
            add(R.id.tvTabFourth)
        }

        tabIds.forEachIndexed { index, id ->
            val tv = switchTabLayout.findViewById<TextView>(id)
            tv.safeClickListener {
                patientListViewModel.selectedNavTab = tabs.getOrNull(index)
                changeTab(index)
                scrollToTab(tv, offset = 50 * index)
            }
            tvTabs.add(tv)
        }

        equalizeTabWidths()
        handleOrientation()
    }

    private fun scrollToTab(
        view: View,
        offset: Int,
    ) {
        if (resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT) {
            view.post {
                (switchTabLayout.parent as? HorizontalScrollView)?.smoothScrollTo(
                    view.left - offset,
                    0,
                )
            }
        }
    }

    private fun equalizeTabWidths() {
        switchTabLayout.post {
            val visibleTabs = tvTabs.take(tabs.size)
            val tabContainer = (switchTabLayout as? ViewGroup)?.getChildAt(0)
            val availableWidth =
                switchTabLayout.width -
                    (tabContainer?.paddingStart ?: 0) -
                    (tabContainer?.paddingEnd ?: 0)
            val contentWidth = visibleTabs.maxOf { it.measuredWidth }
            val tabWidth = maxOf(contentWidth, availableWidth / visibleTabs.size)

            visibleTabs.forEach {
                it.layoutParams = it.layoutParams.apply {
                    width = tabWidth
                }
            }
        }
    }

    private val pagerListener = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageScrolled(
            position: Int,
            positionOffset: Float,
            positionOffsetPixels: Int,
        ) {
            super.onPageScrolled(position, positionOffset, positionOffsetPixels)
            updateSelection(position)

            when (position) {
                0 -> {
                    if (resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT) {
                        (switchTabLayout as? HorizontalScrollView)?.smoothScrollTo(0, 0)
                    }
                }

                1 -> {
                    findViewById<View>(R.id.tvTabSecond)?.post {
                        (switchTabLayout as? HorizontalScrollView)?.smoothScrollTo(
                            findViewById<View>(R.id.tvTabSecond)?.left?.minus(0) ?: 0,
                            0,
                        )
                    }
                }

                2 -> {
                    findViewById<View>(R.id.tvTabMiddle)?.post {
                        (switchTabLayout as? HorizontalScrollView)?.smoothScrollTo(
                            findViewById<View>(R.id.tvTabMiddle)?.left?.minus(60) ?: 0,
                            0,
                        )
                    }
                }

                3 -> {
                    findViewById<View>(R.id.tvTabFourth)?.post {
                        (switchTabLayout as? HorizontalScrollView)?.smoothScrollTo(
                            findViewById<View>(R.id.tvTabFourth)?.left?.minus(150) ?: 0,
                            0,
                        )
                    }
                }
            }
        }

        override fun onPageSelected(position: Int) {
            super.onPageSelected(position)
            val tabType = tabs.getOrNull(position)
            patientListViewModel.selectedNavTab = tabType
            if (tabType == ConfigDefinedParams.SCREENED) {
                patientListViewModel.filter?.patientType = null
            }
        }
    }

    private fun changeTab(position: Int) {
        viewPager.setCurrentItem(position, false)
    }

    private fun updateSelection(selectedIndex: Int) {
        tvTabs.forEachIndexed { index, textView ->
            textView.isSelected = index == selectedIndex
        }
    }

    private fun setPager() {
        switchTabLayout.visibility = if (patientListViewModel.origin != UIConstants.FOLLOW_UP) {
            View.GONE
        } else {
            View.VISIBLE
        }

        if (tabs.isNotEmpty()) {
            applyBg(tabs)
            if (patientListViewModel.origin != UIConstants.FOLLOW_UP) {
                viewPager.isUserInputEnabled = false // Restrict scroll
            } else {
                viewPager.isUserInputEnabled = tabs.size > 1 // Allow scroll for others
                viewPager.registerOnPageChangeCallback(pagerListener)
            }

            val adapter = PatientsPagerAdapter(
                supportFragmentManager,
                lifecycle,
                tabs,
                patientListViewModel.origin,
            )
            viewPager.adapter = adapter
            if (patientListViewModel.selectedNavTab == null) {
                patientListViewModel.selectedNavTab = tabs.first()
            }
        }
    }

    private fun buildTabs(): List<String> =
        if (patientListViewModel.origin == UIConstants.FOLLOW_UP) {
            if (CommonUtils.isNurse() || CommonUtils.isHealthEducator()) {
                listOf(
                    ConfigDefinedParams.SCREENED,
                    ConfigDefinedParams.OVERDUE,
                    ConfigDefinedParams.MISSED_VISIT,
                    ConfigDefinedParams.LTF,
                )
            } else {
                listOf(
                    ConfigDefinedParams.OVERDUE,
                    ConfigDefinedParams.MISSED_VISIT,
                    ConfigDefinedParams.LTF,
                )
            }
        } else {
            listOf(ConfigDefinedParams.SCREENED)
        }

    fun tabText(tabType: String): String =
        when (tabType) {
            ConfigDefinedParams.SCREENED -> {
                getString(R.string.screening)
            }

            ConfigDefinedParams.OVERDUE -> {
                getString(R.string.overdue)
            }

            ConfigDefinedParams.MISSED_VISIT -> {
                getString(R.string.missed_visit)
            }

            ConfigDefinedParams.LTF -> {
                getString(R.string.ltf)
            }

            else -> {
                ""
            }
        }

    private fun applyBg(tabs: List<String>) {
        tabs.forEachIndexed { index, tabType ->
            val tv = tvTabs[index]
            tv.visibility = View.VISIBLE
            tv.text = tabText(tabType)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        viewPager.unregisterOnPageChangeCallback(pagerListener)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        handleOrientation()
    }

    private fun handleOrientation() {
        val tabletSize =
            resources.getBoolean(R.bool.isLargeTablet) || resources.getBoolean(R.bool.isTablet)

        patientListViewModel.spanCount = when {
            tabletSize &&
                resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT &&
                patientListViewModel.origin == UIConstants.FOLLOW_UP -> DefinedParams.SPAN_COUNT_2

            tabletSize -> DefinedParams.SPAN_COUNT_THREE

            else -> DefinedParams.span_count_1
        }

        viewPager.adapter = viewPager.adapter
    }

    override fun getUserJourney(): String? =
        when (patientListViewModel.origin) {
            UIConstants.FOLLOW_UP -> AnalyticsDefinedParams.TELE_SUPPORT_SCREEN
            MenuConstants.MY_PATIENTS_MENU_ID -> AnalyticsDefinedParams.MY_PATIENTS_SCREEN
            MenuConstants.ENROLLMENT -> AnalyticsDefinedParams.REGISTRATION_SCREEN
            MenuConstants.DISPENSE -> AnalyticsDefinedParams.DISPENSE_SEARCH_SCREEN
            else -> null
        }
}
