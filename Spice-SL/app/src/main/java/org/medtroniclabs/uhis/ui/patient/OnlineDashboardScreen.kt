package org.medtroniclabs.uhis.ui.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.common.DateUtils.DATE_FORMAT_ddMMMyyyy
import org.medtroniclabs.uhis.common.DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.registration.CustomDateModel
import org.medtroniclabs.uhis.data.registration.DashboardKpi
import org.medtroniclabs.uhis.data.registration.UserDashboardRequest
import org.medtroniclabs.uhis.data.registration.UserDashboardResponse
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.components.DateField
import org.medtroniclabs.uhis.ui.dashboard.DashboardCardItem
import org.medtroniclabs.uhis.ui.dashboard.DashboardRow
import org.medtroniclabs.uhis.ui.dashboard.dashboardCardList
import org.medtroniclabs.uhis.ui.dashboard.dashboardChoiceRow
import org.medtroniclabs.uhis.ui.patient.viewmodel.OnlineDashboardViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Tabs on the Online Dashboard.
 * NCD is the default. Tele Support is the call KPI tab and is the only tab with Filter.
 */
enum class OnlineDashboardTab {
    NCD,
    TELE_SUPPORT,
}

/**
 * Stateful composable for the Online Dashboard screen.
 *
 * Holds date range and selected tab in Compose. Patient Category lives in the
 * ViewModel so the filter bottom sheet can read and update the same value.
 * Reloads KPIs when the tab or category changes. Date changes keep the current
 * tab and category.
 *
 * Request rules:
 * - NCD tab: `followUpType` is null.
 * - Tele Support + All: `followUpType` is null, meaning all categories combined.
 * - Tele Support + a category: `followUpType` is that category API value.
 *
 * @param viewModel Shared with [OnlineDashboardActivity] and the filter sheet.
 * @param onShowDatePicker Opens the Activity date picker.
 * @param onShowFilter Opens the Patient Category filter bottom sheet.
 */
@Composable
internal fun OnlineDashboardScreen(
    viewModel: OnlineDashboardViewModel,
    onShowDatePicker: (selectedDate: Long, minDate: Long?, maxDate: Long?, onDateSelected: (Long) -> Unit) -> Unit,
    onShowFilter: () -> Unit,
) {
    val context = LocalContext.current
    var fromDate by rememberSaveable { mutableStateOf(firstDayOfCurrentMonth()) }
    var toDate by rememberSaveable { mutableStateOf(today()) }
    var selectedTab by rememberSaveable { mutableStateOf(OnlineDashboardTab.NCD) }
    val patientCategory by viewModel.patientCategory.observeAsState(TeleSupportPatientCategory.ALL)
    val dashboardResource by viewModel.userDashboardDetails.observeAsState()
    val useBanglaLabels = SecuredPreference.getIsTranslationEnabled()

    /**
     * Calls dashboard-count with the current dates, tab, and Tele Support category.
     */
    fun loadDashboard(
        from: Long,
        to: Long,
        tab: OnlineDashboardTab,
        category: TeleSupportPatientCategory,
    ) {
        val followUpType =
            if (tab == OnlineDashboardTab.TELE_SUPPORT) {
                category.apiValue
            } else {
                null
            }
        viewModel.getUserDashboardDetails(
            context = context,
            request = UserDashboardRequest(
                tenantId = SecuredPreference.getTenantId(),
                userId = SecuredPreference.getUserFhirId(),
                customDate = CustomDateModel(
                    startDate = formatApiDate(from, endOfDay = false),
                    endDate = formatApiDate(to, endOfDay = true),
                ),
                followUpType = followUpType,
            ),
        )
    }

    /**
     * Logs the new date range and reloads KPIs without resetting tab or category.
     */
    fun onDateRangeChanged(
        from: Long,
        to: Long,
    ) {
        viewModel.setAnalyticsData(
            eventName = AnalyticsDefinedParams.DASHBOARD_DATE_RANGE_APPLY_TRIGGERED,
            additionalParams = mapOf(
                AnalyticsDefinedParams.DASHBOARD_DATE_RANGE_FROM to formatDate(from),
                AnalyticsDefinedParams.DASHBOARD_DATE_RANGE_TO to formatDate(to),
            ),
        )
        loadDashboard(from, to, selectedTab, patientCategory)
    }

    LaunchedEffect(selectedTab, patientCategory) {
        loadDashboard(fromDate, toDate, selectedTab, patientCategory)
    }

    OnlineDashboardContent(
        dashboardResource = dashboardResource,
        selectedTab = selectedTab,
        patientCategory = patientCategory,
        useBanglaLabels = useBanglaLabels,
        fromDate = fromDate,
        toDate = toDate,
        onTabSelected = { tab ->
            selectedTab = tab
        },
        onFromDateClick = {
            onShowDatePicker(fromDate, null, toDate) { selectedDate ->
                fromDate = selectedDate
                onDateRangeChanged(fromDate, toDate)
            }
        },
        onToDateClick = {
            onShowDatePicker(toDate, fromDate, today()) { selectedDate ->
                toDate = selectedDate
                onDateRangeChanged(fromDate, toDate)
            }
        },
        onFilterClick = onShowFilter,
    )
}

/**
 * Stateless UI for the Online Dashboard.
 *
 * Draws tabs, From/To dates, the Tele Support Filter button, KPI cards from
 * backend `kpis`, a loading overlay, and No Records when the API returns no
 * cards for the current tab.
 */
@Composable
internal fun OnlineDashboardContent(
    dashboardResource: Resource<UserDashboardResponse>?,
    selectedTab: OnlineDashboardTab,
    patientCategory: TeleSupportPatientCategory,
    useBanglaLabels: Boolean,
    fromDate: Long,
    toDate: Long,
    onTabSelected: (OnlineDashboardTab) -> Unit,
    onFromDateClick: () -> Unit,
    onToDateClick: () -> Unit,
    onFilterClick: () -> Unit,
) {
    // Cards come only from backend kpis, then split by the current tab.
    val kpiRows =
        dashboardKpiRows(
            kpis = dashboardResource?.data?.kpis,
            selectedTab = selectedTab,
            useBanglaLabels = useBanglaLabels,
        )
    // After load/error, an empty tab list is shown as No Records. Loading keeps the overlay.
    val showNoRecords =
        dashboardResource != null &&
            dashboardResource.state != ResourceState.LOADING &&
            kpiRows.isEmpty()
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colorResource(R.color.white),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                dashboardChoiceRow(
                    items = OnlineDashboardTab.entries,
                    selectedItem = selectedTab,
                    labelRes = { tab ->
                        if (tab == OnlineDashboardTab.NCD) {
                            R.string.ncd
                        } else {
                            R.string.tele_support
                        }
                    },
                    onItemSelected = onTabSelected,
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            horizontal = dimensionResource(R.dimen._15sdp),
                            vertical = dimensionResource(R.dimen._20sdp),
                        ),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen._16sdp)),
                    ) {
                        DateField(
                            label = stringResource(R.string.from),
                            date = remember(fromDate) { formatDate(fromDate) },
                            onClick = onFromDateClick,
                            modifier = Modifier.weight(1f),
                        )
                        DateField(
                            label = stringResource(R.string.to),
                            date = remember(toDate) { formatDate(toDate) },
                            onClick = onToDateClick,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (selectedTab == OnlineDashboardTab.TELE_SUPPORT) {
                        Spacer(modifier = Modifier.height(dimensionResource(R.dimen._16sdp)))
                        OnlineDashboardFilterButton(
                            category = patientCategory,
                            onClick = onFilterClick,
                        )
                    }
                    Spacer(modifier = Modifier.height(dimensionResource(R.dimen._20sdp)))
                    if (showNoRecords) {
                        Text(
                            text = stringResource(R.string.no_records_found),
                            color = colorResource(R.color.secondary_black),
                            fontSize = 16.sp,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        dashboardCardList(
                            rows = kpiRows,
                            showPlaceholderCount = false,
                        )
                    }
                }
            }

            if (dashboardResource?.state == ResourceState.LOADING) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colorResource(R.color.loading_transparent_variant)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colorResource(R.color.white))
                }
            }
        }
    }
}

/**
 * Filter entry on the Tele Support tab.
 * Shows "Filter" for All, and "Filter (1)" when a category is applied.
 */
@Composable
private fun OnlineDashboardFilterButton(
    category: TeleSupportPatientCategory,
    onClick: () -> Unit,
) {
    val filterLabel =
        if (category == TeleSupportPatientCategory.ALL) {
            stringResource(R.string.filter)
        } else {
            stringResource(R.string.filter_count, "1")
        }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button)
            .padding(vertical = dimensionResource(R.dimen._8sdp)),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_filter_icon),
            contentDescription = null,
            tint = colorResource(R.color.cobalt_blue),
            modifier = Modifier.size(dimensionResource(R.dimen._16sdp)),
        )
        Spacer(modifier = Modifier.size(dimensionResource(R.dimen._8sdp)))
        Text(
            text = filterLabel,
            color = colorResource(R.color.cobalt_blue),
            fontSize = 16.sp,
        )
    }
}

/**
 * Builds cards from the backend [kpis] list only. No local placeholder KPIs.
 *
 * The API currently returns NCD and Tele Support items in one list, with no
 * tab field. Tele Support keys are identified by name: they contain `call`,
 * `tele`, or `uhc`. NCD shows the remaining keys.
 *
 * Title comes from `bn` or `en`. Value is kept as text so `00:00` and `0.00`
 * stay unchanged. Missing kpis become an empty list for No Records.
 */
private fun dashboardKpiRows(
    kpis: List<DashboardKpi>?,
    selectedTab: OnlineDashboardTab,
    useBanglaLabels: Boolean,
): List<DashboardRow> =
    kpis.orEmpty().mapNotNull { kpi ->
        val key = kpi.key?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        val isTeleSupportKpi =
            key.contains("call", ignoreCase = true) ||
                key.contains("tele", ignoreCase = true) ||
                key.contains("uhc", ignoreCase = true)
        val belongsToTab =
            if (selectedTab == OnlineDashboardTab.TELE_SUPPORT) {
                isTeleSupportKpi
            } else {
                !isTeleSupportKpi
            }
        if (!belongsToTab) {
            return@mapNotNull null
        }
        val title = kpiTitle(kpi, useBanglaLabels) ?: return@mapNotNull null
        DashboardRow.Card(
            DashboardCardItem(
                key = key,
                title = title,
                // Keep API text as-is so `00:00` and `0.00` are not converted.
                // Missing value still shows 0 on the card.
                count = kpi.value ?: "0",
            ),
        )
    }

/**
 * Picks the English or Bangla label from the backend KPI.
 * Returns null when the backend did not send a title.
 */
private fun kpiTitle(
    kpi: DashboardKpi,
    useBanglaLabels: Boolean,
): String? {
    val localized =
        if (useBanglaLabels) {
            kpi.bn?.takeIf { it.isNotBlank() } ?: kpi.en
        } else {
            kpi.en?.takeIf { it.isNotBlank() } ?: kpi.bn
        }
    return localized?.takeIf { it.isNotBlank() }
}

/**
 * Formats a timestamp into a display date string.
 */
private fun formatDate(date: Long): String = SimpleDateFormat(DATE_FORMAT_ddMMMyyyy, Locale.getDefault()).format(date)

private val utcTimeZone: TimeZone = TimeZone.getTimeZone("GMT+00:00")

/**
 * Returns the start-of-day timestamp for the first day of the current month.
 */
private fun firstDayOfCurrentMonth(): Long =
    Calendar
        .getInstance()
        .apply {
            set(Calendar.DAY_OF_MONTH, 1)
            setStartOfDay()
        }.timeInMillis

/**
 * Returns the start-of-day timestamp for the current date.
 */
private fun today(): Long =
    Calendar
        .getInstance()
        .apply {
            setStartOfDay()
        }.timeInMillis

private fun Calendar.setStartOfDay() {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}

/**
 * Formats a date timestamp into the ISO format string required by the API.
 *
 * @param date The date in milliseconds.
 * @param endOfDay Whether to set the timestamp to the end of the day (23:59:59 UTC).
 */
private fun formatApiDate(
    date: Long,
    endOfDay: Boolean,
): String {
    val localDate = Calendar.getInstance().apply { timeInMillis = date }
    val utcDate = Calendar.getInstance(utcTimeZone).apply {
        clear()
        set(
            localDate.get(Calendar.YEAR),
            localDate.get(Calendar.MONTH),
            localDate.get(Calendar.DAY_OF_MONTH),
            if (endOfDay) 23 else 0,
            if (endOfDay) 59 else 0,
            if (endOfDay) 59 else 0,
        )
    }
    return SimpleDateFormat(DATE_FORMAT_yyyyMMddHHmmssZZZZZ, Locale.ENGLISH)
        .apply {
            timeZone = utcTimeZone
        }.format(utcDate.time)
}
