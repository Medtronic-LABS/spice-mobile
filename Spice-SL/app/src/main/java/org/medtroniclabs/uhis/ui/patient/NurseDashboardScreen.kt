package org.medtroniclabs.uhis.ui.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.common.DateUtils.DATE_FORMAT_ddMMMyyyy
import org.medtroniclabs.uhis.common.DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.registration.CustomDateModel
import org.medtroniclabs.uhis.data.registration.UserDashboardRequest
import org.medtroniclabs.uhis.data.registration.UserDashboardResponse
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.components.DateField
import org.medtroniclabs.uhis.ui.dashboard.DashboardCardItem
import org.medtroniclabs.uhis.ui.dashboard.DashboardConstants
import org.medtroniclabs.uhis.ui.dashboard.DashboardRow
import org.medtroniclabs.uhis.ui.dashboard.dashboardCardList
import org.medtroniclabs.uhis.ui.patient.viewmodel.NurseDashboardViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Stateful composable for the Nurse Dashboard screen.
 *
 * Manages the date range state, fetches user dashboard metrics from [NurseDashboardViewModel],
 * and handles date picker interactions.
 *
 * @param viewModel The [NurseDashboardViewModel] instance injected via Hilt.
 * @param onShowDatePicker Callback to trigger the date picker dialog.
 */
@Composable
internal fun NurseDashboardScreen(
    viewModel: NurseDashboardViewModel = hiltViewModel(),
    onShowDatePicker: (selectedDate: Long, minDate: Long?, maxDate: Long?, onDateSelected: (Long) -> Unit) -> Unit,
) {
    val context = LocalContext.current
    var fromDate by rememberSaveable { mutableStateOf(firstDayOfCurrentMonth()) }
    var toDate by rememberSaveable { mutableStateOf(today()) }
    val dashboardResource by viewModel.userDashboardDetails.observeAsState()

    fun loadDashboard(
        from: Long,
        to: Long,
    ) {
        viewModel.getUserDashboardDetails(
            context = context,
            request = UserDashboardRequest(
                tenantId = SecuredPreference.getTenantId(),
                userId = SecuredPreference.getUserFhirId(),
                customDate = CustomDateModel(
                    startDate = formatApiDate(from, endOfDay = false),
                    endDate = formatApiDate(to, endOfDay = true),
                ),
            ),
        )
    }

    fun onDateRangeChanged(
        from: Long,
        to: Long,
    ) {
        viewModel.setAnalyticsData(
            eventName = AnalyticsDefinedParams.DASHBOARD_DATE_RANGE_APPLY_TRIGGERED,
            additionalParams = mapOf(
                AnalyticsDefinedParams.DASHBOARD_DATE_RANGE_FROM to formatDisplayDate(from),
                AnalyticsDefinedParams.DASHBOARD_DATE_RANGE_TO to formatDisplayDate(to),
            ),
        )
        loadDashboard(from, to)
    }

    LaunchedEffect(Unit) {
        loadDashboard(fromDate, toDate)
    }

    NurseDashboardContent(
        dashboardResource = dashboardResource,
        fromDate = fromDate,
        toDate = toDate,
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
    )
}

/**
 * Stateless UI composable for the Nurse Dashboard content.
 *
 * Renders the date range selection fields, the list of dashboard metric cards,
 * and a loading indicator when data is being fetched.
 *
 * @param dashboardResource Resource containing [UserDashboardResponse] data or loading state.
 * @param fromDate The selected start date in milliseconds.
 * @param toDate The selected end date in milliseconds.
 * @param onFromDateClick Callback triggered when the "From" date field is clicked.
 * @param onToDateClick Callback triggered when the "To" date field is clicked.
 */
@Composable
internal fun NurseDashboardContent(
    dashboardResource: Resource<UserDashboardResponse>?,
    fromDate: Long,
    toDate: Long,
    onFromDateClick: () -> Unit,
    onToDateClick: () -> Unit,
) {
    val entity = dashboardResource?.data ?: UserDashboardResponse()
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colorResource(R.color.white),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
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
                        date = formatDate(fromDate),
                        onClick = onFromDateClick,
                        modifier = Modifier.weight(1f),
                    )
                    DateField(
                        label = stringResource(R.string.to),
                        date = formatDate(toDate),
                        onClick = onToDateClick,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen._20sdp)))
                dashboardCardList(
                    rows = dashboardRows(entity),
                    showPlaceholderCount = dashboardResource?.data == null,
                )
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
 * Maps the [UserDashboardResponse] entity metrics to a list of [DashboardRow] items.
 */
@Composable
private fun dashboardRows(entity: UserDashboardResponse): List<DashboardRow> =
    listOf(
        dashboardCard(
            key = DashboardConstants.CARD_MEDICAL_REVIEW,
            title = stringResource(R.string.follow_up),
            count = entity.medicalReview,
        ),
        dashboardCard(
            key = DashboardConstants.CARD_REGISTERED,
            title = stringResource(R.string.registered),
            count = entity.registered,
        ),
        dashboardCard(
            key = DashboardConstants.CARD_HYPERTENSION_ONLY,
            title = stringResource(R.string.hypertension),
            count = entity.hypertensionOnly,
        ),
        dashboardCard(
            key = DashboardConstants.CARD_DIABETES_ONLY,
            title = stringResource(R.string.diabetes),
            count = entity.diabetesOnly,
        ),
        dashboardCard(
            key = DashboardConstants.CARD_HYPERTENSION_AND_DIABETES,
            title = stringResource(R.string.both_hypertension_and_diabetes),
            count = entity.hypertensionAndDiabetes,
        ),
    ).map(DashboardRow::Card)

/**
 * Creates a [DashboardCardItem] with default count 0 when count is null.
 */
private fun dashboardCard(
    key: String,
    title: String,
    count: Int?,
): DashboardCardItem = DashboardCardItem(key, title, count ?: 0)

/**
 * Formats a timestamp into a display date string.
 */
@Composable
private fun formatDate(date: Long): String =
    remember(date) {
        SimpleDateFormat(DATE_FORMAT_ddMMMyyyy, Locale.getDefault()).format(date)
    }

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
 * Formats a timestamp for analytics logging.
 */
private fun formatDisplayDate(date: Long): String = SimpleDateFormat(DATE_FORMAT_ddMMMyyyy, Locale.getDefault()).format(date)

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
