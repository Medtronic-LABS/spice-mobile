package org.medtroniclabs.uhis.ui.patient

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams.DASHBOARD_SCREEN
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.theme.SpiceTheme
import java.util.Calendar

@AndroidEntryPoint
class NurseDashboardActivity : BaseActivity() {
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

    private fun dashboardContent(): ComposeView =
        ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SpiceTheme {
                    NurseDashboardScreen(
                        onShowDatePicker = ::showDatePicker,
                    )
                }
            }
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
