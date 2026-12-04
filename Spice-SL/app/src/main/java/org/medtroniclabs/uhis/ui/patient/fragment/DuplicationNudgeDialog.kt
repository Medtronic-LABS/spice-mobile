package org.medtroniclabs.uhis.ui.patient.fragment

import android.R
import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.core.content.ContextCompat
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.setDialogPercent
import org.medtroniclabs.uhis.appextensions.textOrHyphen
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.databinding.DialogDuplicationNudgeBinding
import org.medtroniclabs.uhis.databinding.LayoutDuplicatePatientBinding
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.mappingkey.Screening
import org.medtroniclabs.uhis.ui.BaseDialogFragment

class DuplicationNudgeDialog(private val callback: () -> Unit) :
    BaseDialogFragment<DialogDuplicationNudgeBinding>(), View.OnClickListener {
    companion object {
        const val TAG = "DuplicationNudgeDialog"
        const val PATIENT_INFO = "PatientInfo"

        fun newInstance(
            patientInfo: String?,
            callback: () -> Unit,
        ): DuplicationNudgeDialog {
            val args = Bundle()
            args.putString(PATIENT_INFO, patientInfo)
            val fragment = DuplicationNudgeDialog(callback)
            fragment.arguments = args
            return fragment
        }
    }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): DialogDuplicationNudgeBinding {
        binding = DialogDuplicationNudgeBinding.inflate(inflater, container, false)
        val window: Window? = dialog?.window
        window?.setBackgroundDrawableResource(R.color.transparent)
        return binding
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        isCancelable = false
        setViews()
    }

    private fun setViews() {
        requireArguments().getString(PATIENT_INFO)?.let { patientInfo ->
            StringConverter.convertStringToMap(patientInfo)?.let { map ->
                binding.apply {
                    addView(
                        Pair(
                            getString(org.medtroniclabs.uhis.R.string.name),
                            map[DefinedParams.NAME]?.toString().textOrHyphen(),
                        ),
                        Pair(
                            getString(org.medtroniclabs.uhis.R.string.mobile_number),
                            map[Screening.phoneNumber]?.toString().textOrHyphen(),
                        ),
                    )

                    val patientId = map[org.medtroniclabs.uhis.common.DefinedParams.ProgramId]?.toString()

                    addView(
                        Pair(
                            getIdentityLabel(map[DefinedParams.IDENTITY_TYPE]?.toString()),
                            map[Screening.identityValue]?.toString().textOrHyphen(),
                        ),
                        if (patientId.isNullOrBlank()) {
                            Pair(
                                getString(org.medtroniclabs.uhis.R.string.empty),
                                getString(org.medtroniclabs.uhis.R.string.empty),
                            )
                        } else {
                            Pair(
                                getString(org.medtroniclabs.uhis.R.string.patient_id),
                                patientId,
                            )
                        },
                    )

                    // Show Edit only when the existing patient is ENROLLED.
                    if (isExistingPatientRegistered(map)) {
                        showRegisteredDuplicateOnly()
                    } else {
                        doEnrollment()
                    }

                    btnEdit.safeClickListener(this@DuplicationNudgeDialog)
                    btnPrimary.safeClickListener(this@DuplicationNudgeDialog)
                    ivClose.safeClickListener(this@DuplicationNudgeDialog)
                }
            }
        }
    }

    /**
     * True when the 409 entity's patientStatus is ENROLLED.
     */
    private fun isExistingPatientRegistered(map: Map<String, Any>): Boolean =
        map[DefinedParams.PATIENT_STATUS]?.toString().equals(DefinedParams.ENROLLED, ignoreCase = true)

    private fun getIdentityLabel(identityType: String?): String =
        when {
            identityType.isNullOrEmpty() || identityType == DefinedParams.NA -> ""
            identityType == DefinedParams.IDENTITY_TYPE_BRN -> requireContext().getString(org.medtroniclabs.uhis.R.string.brn)
            else -> requireContext().getString(org.medtroniclabs.uhis.R.string.national_id)
        }

    private fun addView(
        left: Pair<String, String>,
        right: Pair<String, String>,
    ) {
        val view = LayoutDuplicatePatientBinding.inflate(layoutInflater)
        view.tvKeyLeft.text = left.first
        view.tvValueLeft.text = left.second

        view.tvKeyRight.text = right.first
        view.tvValueRight.text = right.second
        binding.llRoot.addView(view.root)
    }

    private fun doEnrollment() {
        binding.apply {
            applyMessageStyle(
                org.medtroniclabs.uhis.R.drawable.bg_warning_lite,
                org.medtroniclabs.uhis.R.drawable.ic_warning,
                org.medtroniclabs.uhis.R.string.duplicate_patient_not_registered,
            )
            primaryGroup.visible()
            btnPrimary.text = getString(org.medtroniclabs.uhis.R.string.proceed)
        }
    }

    /**
     * ENROLLED duplicate: show Edit only (hide Proceed / primary action).
     */
    private fun showRegisteredDuplicateOnly() {
        binding.apply {
            applyMessageStyle(
                org.medtroniclabs.uhis.R.drawable.bg_warning_lite,
                org.medtroniclabs.uhis.R.drawable.ic_warning,
                org.medtroniclabs.uhis.R.string.patient_already_enrolled,
            )
            primaryGroup.gone()
        }
    }

    private fun applyMessageStyle(
        bg: Int,
        img: Int,
        message: Int,
    ) {
        binding.apply {
            val context = requireContext()
            llMessage.background = ContextCompat.getDrawable(context, bg)
            ivInformation.setImageDrawable(ContextCompat.getDrawable(context, img))
            tvMessage.text = getString(message)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        handleConfiguration()
    }

    override fun onStart() {
        super.onStart()
        handleConfiguration()
    }

    private fun handleConfiguration() {
        val isTablet = CommonUtils.checkIsTablet(requireContext())
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        when {
            isTablet && isLandscape -> setDialogPercent(50, 90)
            isTablet -> setDialogPercent(80, 50)
            else -> setDialogPercent(95, 65)
        }
    }

    override fun onClick(view: View?) {
        when (view?.id) {
            org.medtroniclabs.uhis.R.id.btnPrimary -> {
                baseViewModel.setAnalyticsData(eventName = AnalyticsDefinedParams.DUPLICATE_PATIENT_NUDGE_DIALOG_PROCEED)
                dismiss()
                callback.invoke()
            }

            org.medtroniclabs.uhis.R.id.btnEdit -> {
                baseViewModel.setAnalyticsData(eventName = AnalyticsDefinedParams.DUPLICATE_PATIENT_NUDGE_DIALOG_EDIT)
                dismiss()
            }

            org.medtroniclabs.uhis.R.id.ivClose -> {
                baseViewModel.setAnalyticsData(eventName = AnalyticsDefinedParams.DUPLICATE_PATIENT_NUDGE_DIALOG_CLOSE)
                dismiss()
            }
        }
    }

    override fun getUserJourney(): String = AnalyticsDefinedParams.DUPLICATE_PATIENT_NUDGE_DIALOG
}
