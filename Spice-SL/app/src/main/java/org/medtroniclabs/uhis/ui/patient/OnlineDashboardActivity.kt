package org.medtroniclabs.uhis.ui.patient

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.viewModels
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams.DASHBOARD_SCREEN
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.patient.viewmodel.OnlineDashboardViewModel
import org.medtroniclabs.uhis.ui.theme.SpiceTheme
import java.util.Calendar

/**
 * Online Dashboard host.
 * Owns the shared [OnlineDashboardViewModel] so Compose and the filter sheet
 * use the same Patient Category. Date picker and filter sheet are opened here
 * because those are platform dialogs, not Compose.
 */
@AndroidEntryPoint
class OnlineDashboardActivity : BaseActivity() {
    private val viewModel: OnlineDashboardViewModel by viewModels()
    private var datePickerDialog: DatePickerDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setMainContentView(
            dashboardContent(),
            title = getString(R.string.dashboard),
            isToolbarVisible = true,
            homeAndBackVisibility = Pair(true, true),
        )
    }

    override fun onDestroy() {
        datePickerDialog?.dismiss()
        datePickerDialog = null
        super.onDestroy()
    }

    /**
     * Hosts [OnlineDashboardScreen] and passes the Activity ViewModel, date picker,
     * and filter sheet openers.
     */
    private fun dashboardContent(): ComposeView =
        ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SpiceTheme {
                    OnlineDashboardScreen(
                        viewModel = viewModel,
                        onShowDatePicker = ::showDatePicker,
                        onShowFilter = ::showPatientCategoryFilter,
                    )
                }
            }
        }

    /**
     * Opens the Patient Category filter. Ignores a second tap while it is already showing.
     */
    private fun showPatientCategoryFilter() {
        if (supportFragmentManager.findFragmentByTag(OnlineDashboardFilterBottomSheetDialogFragment.TAG) != null) {
            return
        }
        OnlineDashboardFilterBottomSheetDialogFragment
            .newInstance()
            .show(supportFragmentManager, OnlineDashboardFilterBottomSheetDialogFragment.TAG)
    }

    private fun showDatePicker(
        selectedDate: Long,
        minDate: Long? = null,
        maxDate: Long? = null,
        onDateSelected: (Long) -> Unit,
    ) {
        if (datePickerDialog != null) return
        val selectedCalendar = Calendar.getInstance().apply { timeInMillis = selectedDate }
        datePickerDialog =
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    onDateSelected(calendarDate(year, month, dayOfMonth))
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH),
            ).apply {
                minDate?.let { datePicker.minDate = it }
                maxDate?.let { datePicker.maxDate = it }
                setOnDismissListener { datePickerDialog = null }
                show()
            }
    }

    override fun getUserJourney(): String = DASHBOARD_SCREEN

    companion object {
        private fun calendarDate(
            year: Int,
            month: Int,
            dayOfMonth: Int,
        ): Long =
            Calendar
                .getInstance()
                .apply {
                    clear()
                    set(year, month, dayOfMonth)
                }.timeInMillis
    }
}
