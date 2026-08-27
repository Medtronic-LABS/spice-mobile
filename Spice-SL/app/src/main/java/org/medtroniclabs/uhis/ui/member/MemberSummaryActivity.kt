package org.medtroniclabs.uhis.ui.member

import android.content.Intent
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import android.widget.Toast
import androidx.activity.viewModels
import androidx.core.view.GravityCompat
import androidx.core.widget.PopupWindowCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.SnapHelper
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams.MEMBER_DETAILS_SCREEN
import org.medtroniclabs.uhis.appextensions.adjustHeightToView
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.navigateToNext
import org.medtroniclabs.uhis.appextensions.navigateToPrevious
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.CommonUtils.getAgeFromDOB
import org.medtroniclabs.uhis.common.CommonUtils.getGenderText
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.databinding.ActivityMemberSummaryBinding
import org.medtroniclabs.uhis.databinding.PopupMemberSummaryDateSelectionBinding
import org.medtroniclabs.uhis.db.entity.HouseholdMemberEntity
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.SignedNumberDialog
import org.medtroniclabs.uhis.ui.home.AssessmentToolsActivity
import org.medtroniclabs.uhis.ui.household.adapter.DateSelectionAdapter

/**
 * Screen to display member details with services they have received
 * Ticket : https://mdtlabs.atlassian.net/browse/UHIS-282
 */
@AndroidEntryPoint
class MemberSummaryActivity : BaseActivity(), View.OnClickListener {
    private lateinit var binding: ActivityMemberSummaryBinding

    private lateinit var pagerHelper: SnapHelper

    private lateinit var layoutManager: LinearLayoutManager

    private lateinit var adapter: MemberAssessmentHistoryAdapter

    private val memberSummaryViewModel: MemberSummaryViewModel by viewModels()

    private var history: List<MemberAssessmentHistoryEntity>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMemberSummaryBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            isToolbarVisible = true,
            homeAndBackVisibility = true to true,
        )
        memberSummaryViewModel.initialize(intent)
        showLoading()
        initializeView()
        setListeners()
        attachObservers()
    }

    override fun onDestroy() {
        binding.rvServiceHistory.removeOnScrollListener(scrollListener)
        super.onDestroy()
    }

    private fun initializeView() {
        supportFragmentManager
            .beginTransaction()
            .add(binding.fragmentContainer.id, MemberDetailsFragment())
            .commit()
        layoutManager = LinearLayoutManager(this, RecyclerView.HORIZONTAL, false)
        binding.rvServiceHistory.layoutManager = layoutManager
        pagerHelper = PagerSnapHelper()
        pagerHelper.attachToRecyclerView(binding.rvServiceHistory)
    }

    private fun attachObservers() {
        memberSummaryViewModel.memberDetails.observe(this) {
            val history = it?.history
            this.history = history
            if (history.isNullOrEmpty()) {
                binding.rvServiceHistory.gone()
                binding.emptyErrorMessage.visible()
            } else {
                binding.rvServiceHistory.visible()
                binding.emptyErrorMessage.gone()
                adapter = MemberAssessmentHistoryAdapter(history, it.memberPregnancyDetails)
                binding.rvServiceHistory.adapter = adapter
                if (history.size > 1) {
                    binding.ivLeftArrow.visible()
                    binding.ivDate.visible()
                    binding.ivRightArrow.visible()
                    binding.ivLeftArrow.isEnabled = false
                }
                binding.rvServiceHistory.addOnScrollListener(scrollListener)
            }
            it?.member?.let { member ->
                setTitle(getMemberInfoText(member))
            }
            hideLoading()
        }
    }

    private fun getMemberInfoText(item: HouseholdMemberEntity): String =
        SpannableStringBuilder(
            getString(
                R.string.household_summary_member_info,
                item.name,
                getAgeFromDOB(item.dateOfBirth, this),
                getGenderText(item.gender, this),
            ),
        ).toString()

    private fun setListeners() {
        binding.fabServices.setOnClickListener(this)
        binding.ivLeftArrow.setOnClickListener(this)
        binding.ivDate.setOnClickListener(this)
        binding.ivRightArrow.setOnClickListener(this)
        if (memberSummaryViewModel.isNonProdEnv()) {
            getTitleToolbar().setOnLongClickListener {
                SignedNumberDialog.show(this) {
                    Toast.makeText(this@MemberSummaryActivity, "Updating date by $it days", Toast.LENGTH_SHORT).show()
                    memberSummaryViewModel.mutateAssessmentHistoryDate(it)
                }
                true
            }
        }
    }

    /**
     * Updates service history list height after scrolling settles so the snapped card
     * is fully visible and the RecyclerView wraps that card's measured height.
     */
    private val scrollListener = object : RecyclerView.OnScrollListener() {
        override fun onScrollStateChanged(
            recyclerView: RecyclerView,
            newState: Int,
        ) {
            super.onScrollStateChanged(recyclerView, newState)
            if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                val centerView = pagerHelper.findSnapView(layoutManager)
                if (centerView != null) {
                    binding.rvServiceHistory.adjustHeightToView(centerView)
                }
            }
        }
    }

    override fun onClick(view: View) {
        when (view.id) {
            binding.fabServices.id -> {
                val intent = Intent(this, AssessmentToolsActivity::class.java)
                intent.putExtra(DefinedParams.HOUSEHOLD_ID, memberSummaryViewModel.householdId)
                intent.putExtra(DefinedParams.MEMBER_ID, memberSummaryViewModel.memberId)
                intent.putExtra(DefinedParams.DOB, memberSummaryViewModel.dateOfBirth)
                intent.putExtra(DefinedParams.ENTRY_POINT, memberSummaryViewModel.entryPoint)
                startActivity(intent)
                memberSummaryViewModel.setAnalyticsData(
                    eventName = MEMBER_DETAILS_SCREEN + AnalyticsDefinedParams.START_ASSESSMENT_TRIGGERED,
                )
            }

            binding.ivLeftArrow.id -> {
                val newPosition = binding.rvServiceHistory.navigateToPrevious()
                binding.ivLeftArrow.isEnabled = newPosition > 0
                binding.ivRightArrow.isEnabled = true
                logAssessmentHistoryDateEvent(
                    AnalyticsDefinedParams.MEMBER_ASSESSMENT_HISTORY_PREVIOUS_DATE_TRIGGERED,
                    newPosition,
                )
            }

            binding.ivRightArrow.id -> {
                val newPosition = binding.rvServiceHistory.navigateToNext()
                binding.ivLeftArrow.isEnabled = true
                binding.ivRightArrow.isEnabled = newPosition < adapter.itemCount - 1
                logAssessmentHistoryDateEvent(
                    AnalyticsDefinedParams.MEMBER_ASSESSMENT_HISTORY_NEXT_DATE_TRIGGERED,
                    newPosition,
                )
            }

            binding.ivDate.id -> {
                history?.let { history ->
                    showDateSelectionPopUpWindow(history)
                }
            }
        }
    }

    private fun showDateSelectionPopUpWindow(history: List<MemberAssessmentHistoryEntity>) {
        val dateSelectionBinding = PopupMemberSummaryDateSelectionBinding.inflate(layoutInflater)
        val popUpWindow = PopupWindow(
            dateSelectionBinding.root,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true,
        )
        popUpWindow.isOutsideTouchable = true
        val adapter = DateSelectionAdapter(
            history,
        ) { position ->
            popUpWindow.dismiss()
            binding.ivLeftArrow.isEnabled = position > 0
            binding.ivRightArrow.isEnabled = position < adapter.itemCount - 1
            binding.rvServiceHistory.smoothScrollToPosition(position)
            logAssessmentHistoryDateEvent(
                AnalyticsDefinedParams.MEMBER_ASSESSMENT_HISTORY_DATE_SELECTED_TRIGGERED,
                position,
            )
        }
        dateSelectionBinding.rvDateList.adapter = adapter
        PopupWindowCompat.showAsDropDown(
            popUpWindow,
            binding.ivDate,
            0,
            0,
            GravityCompat.START,
        )
    }

    private fun logAssessmentHistoryDateEvent(
        eventName: String,
        position: Int,
    ) {
        val selectedDate = history?.getOrNull(position)?.visitDate
        val visitDates = history?.mapNotNull { it.visitDate }
        memberSummaryViewModel.setAnalyticsData(
            eventName = eventName,
            additionalParams = mapOf(
                AnalyticsDefinedParams.MEMBER_ASSESSMENT_HISTORY_SELECTED_DATE to selectedDate,
                AnalyticsDefinedParams.MEMBER_ASSESSMENT_HISTORY_MIN_DATE to visitDates?.lastOrNull(),
                AnalyticsDefinedParams.MEMBER_ASSESSMENT_HISTORY_MAX_DATE to visitDates?.firstOrNull(),
            ),
        )
    }

    override fun getUserJourney(): String = MEMBER_DETAILS_SCREEN
}
