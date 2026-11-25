package org.medtroniclabs.uhis.ui.patient.fragment

import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.CompoundButton
import android.widget.Spinner
import androidx.appcompat.widget.AppCompatSpinner
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.fragment.app.activityViewModels
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.gson.Gson
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.setDialogPercent
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.FilterEnum
import org.medtroniclabs.uhis.common.RoleConstant
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.common.StringConverter
import org.medtroniclabs.uhis.data.model.ChipViewItemModel
import org.medtroniclabs.uhis.data.model.CustomDate
import org.medtroniclabs.uhis.data.model.FilterModel
import org.medtroniclabs.uhis.data.model.PatientFilterByDivisionDistrictUpazila
import org.medtroniclabs.uhis.databinding.FragmentFilterDialogBinding
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.db.entity.SubVillageEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.formgeneration.utility.CustomSpinnerAdapter
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.network.utils.ConnectivityManager
import org.medtroniclabs.uhis.ui.BaseDialogFragment
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.TagListCustomView
import org.medtroniclabs.uhis.ui.followup.FollowUpDefinedParams
import org.medtroniclabs.uhis.ui.patient.FilterSortInterface
import org.medtroniclabs.uhis.ui.patient.UIConstants
import org.medtroniclabs.uhis.ui.patient.util.ViewUtil
import org.medtroniclabs.uhis.ui.patient.viewmodel.PatientListViewModel
import java.util.Calendar
import javax.inject.Inject

@AndroidEntryPoint
class FilterDialogFragment : BaseDialogFragment<FragmentFilterDialogBinding>() {
    private val viewModel: PatientListViewModel by activityViewModels()
    private var filterModel = FilterModel()

    private var divisionSpinnerAdapter: CustomSpinnerAdapter? = null
    private var districtSpinnerAdapter: CustomSpinnerAdapter? = null
    private var upazilaSpinnerAdapter: CustomSpinnerAdapter? = null

    /**
     * Location the Division/District/Upazila dropdowns are (re)filled with. Starts as the applied
     * filter and is set back to the first Tele Support location on Reset.
     */
    private var locationPrefill: PatientFilterByDivisionDistrictUpazila? = null

    private var cvdCategoryAdapter: CustomSpinnerAdapter? = null

    private var tagListCustomView by viewReference<TagListCustomView>()
    private var isTagListCustomViewInitialized = false
    private var daysSinceLastCallTagView by viewReference<TagListCustomView>()
    private var isDaysSinceLastCallTagViewInitialized = false

    private var unionsAdapter: CustomSpinnerAdapter? = null
    private var villagesAdapter: CustomSpinnerAdapter? = null

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    var filterSortInterface: FilterSortInterface? = null

    var teleSupportEventName: String = ""

    companion object {
        const val TAG = "CommonFilterDialogFragment"

        fun newInstance(): FilterDialogFragment = FilterDialogFragment()
    }

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentFilterDialogBinding {
        binding = FragmentFilterDialogBinding.inflate(inflater, container, false)
        isCancelable = false
        dialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)
        return binding
    }

    override fun onStart() {
        super.onStart()
        adjustDialogSize()
    }

    private fun adjustDialogSize() {
        if (CommonUtils.checkIsTablet(requireContext())) {
            setDialogPercent(80, getHeightPercentage())
        } else {
            setDialogPercent(95, getHeightPercentage())
        }
    }

    private fun getHeightPercentage(): Int {
        val orientation = resources.configuration.orientation
        return if (orientation == Configuration.ORIENTATION_LANDSCAPE) {
            75 // Adjusted height for landscape
        } else {
            70
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        adjustDialogSize() // Reapply dialog size on rotation
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        initViews()
        setObservers()
    }

    private fun initViews() {
        binding.apply {
            labelHeader.ivClose.safeClickListener(onClickListener)
            btnApply.safeClickListener(onClickListener)
            btnReset.safeClickListener(onClickListener)
            // touchView.setOnTouchListener(touchListener)
        }
        coreFunction(DefinedParams.FILTER_INIT_PREFILL)
        teleSupportEventName = "${AnalyticsDefinedParams.TELE_SUPPORT_FILTER} ${filterModel.selectedTab}"
    }

    private fun setObservers() {
        viewModel.unionListResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.SUCCESS -> {
                    loadUnionDetails(resourceState.data)
                }

                else -> {
                    // Else block
                }
            }
        }
        viewModel.villageListResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.SUCCESS -> {
                    loadVillageDetails(resourceState.data)
                }

                else -> {
                    // Else block
                }
            }
        }

        viewModel.divisionListLiveData.observe(viewLifecycleOwner) {
            loadDivisionList(it)
        }

        viewModel.districtListLiveData.observe(viewLifecycleOwner) {
            loadDistrictList(it)
        }

        viewModel.upazilaListLiveData.observe(viewLifecycleOwner) {
            loadDistrictUpazilaList(it)
        }
    }

    private fun loadUnionDetails(data: List<VillageEntity>?) {
        val list = ArrayList<Map<String, Any>>()
        list.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.DEFAULT_ID_LABEL,
                DefinedParams.ID to DefinedParams.DEFAULT_SELECT_ID,
            ),
        )
        data?.forEach { site ->
            convertUnionModelToMap(site)?.let {
                list.add(it)
            }
        }
        unionsAdapter?.setData(list)
        binding.lUnionVillage.spinnerUnion.adapter = unionsAdapter

        filterModel.villageId?.let { unionId ->
            list.let { list ->
                val index = list.indexOfFirst { map ->
                    map.containsKey(DefinedParams.ID) &&
                        map[DefinedParams.ID] != null &&
                        CommonUtils.convertType(
                            map[DefinedParams.ID],
                        ) == unionId
                }
                binding.lUnionVillage.spinnerUnion.setSelection(index, true)
            }
        }
    }

    private fun loadVillageDetails(data: List<SubVillageEntity>?) {
        val list = ArrayList<Map<String, Any>>()
        list.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.DEFAULT_ID_LABEL,
                DefinedParams.ID to DefinedParams.DEFAULT_SELECT_ID,
            ),
        )
        data?.forEach { village ->
            convertUnionModelToMap(village)?.let {
                list.add(it)
            }
        }
        villagesAdapter?.setData(list)
        binding.lUnionVillage.apply {
            spinnerVillage.adapter = villagesAdapter
            grpVillage.visibility = View.VISIBLE
        }

        filterModel.subVillageId?.let { villageId ->
            list.let { list ->
                val index = list.indexOfFirst { map ->
                    map.containsKey(DefinedParams.ID) &&
                        map[DefinedParams.ID] != null &&
                        CommonUtils.convertType(
                            map[DefinedParams.ID],
                        ) == villageId
                }
                binding.lUnionVillage.spinnerVillage.setSelection(index, true)
            }
        }
    }

    private fun convertUnionModelToMap(village: Any): Map<String, Any>? {
        val gson = Gson()
        val json = gson.toJson(village)
        return StringConverter.convertStringToMap(json)
    }

    private fun coreFunction(action: String) {
        filterModel = viewModel.filter ?: return

        val role = SecuredPreference
            .getUserDetails()
            ?.roles
            ?.first()
            ?.name ?: ""

        when (filterModel.origin) {
            MenuConstants.MY_PATIENTS_MENU_ID.lowercase() -> {
                filterTypeA(role, action)
            }

            UIConstants.FOLLOW_UP -> {
                filterTypeC(action)
            }
        }
    }

    private fun filterTypeA(
        role: String?,
        action: String,
    ) {
        when (role) {
            RoleConstant.NURSE -> {
                when (action) {
                    DefinedParams.FILTER_INIT_PREFILL -> {
                        // Registration Date
                        binding.lRegistrationDate.apply {
                            root.visibility = View.VISIBLE

                            todayRegistrationChip.setOnCheckedChangeListener(chipListener)
                            yesterdayRegistrationChip.setOnCheckedChangeListener(chipListener)
                            weeklyRegistrationChip.setOnCheckedChangeListener(chipListener)
                            monthlyRegistrationChip.setOnCheckedChangeListener(chipListener)
                            customizeRegistrationChip.setOnCheckedChangeListener(chipListener)

                            customizeChipView(todayRegistrationChip)
                            customizeChipView(yesterdayRegistrationChip)
                            customizeChipView(weeklyRegistrationChip)
                            customizeChipView(monthlyRegistrationChip)
                            customizeChipView(customizeRegistrationChip)

                            tvRegistrationFromDate.safeClickListener(onClickListener)
                            tvRegistrationToDate.safeClickListener(onClickListener)

                            tvRegistrationFromDate.addTextChangedListener(fromToTextWatcher)
                            tvRegistrationToDate.addTextChangedListener(fromToTextWatcher)

                            filterModel.let {
                                todayRegistrationChip.isChecked = it.registrationDate == FilterEnum.TODAY.title
                                yesterdayRegistrationChip.isChecked = it.registrationDate == FilterEnum.YESTERDAY.title
                                weeklyRegistrationChip.isChecked = it.registrationDate == FilterEnum.WEEK.title
                                monthlyRegistrationChip.isChecked = it.registrationDate == FilterEnum.MONTH.title
                                customizeRegistrationChip.isChecked =
                                    filterModel.customRegistrationDate?.startDate != null &&
                                    filterModel.customRegistrationDate?.endDate != null
                                it.customRegistrationDate?.let { customRegistrationDate ->
                                    customRegistrationDate.startDate?.let { fromRegistrationDate ->
                                        tvRegistrationFromDate.text = DateUtils.convertDateTimeToDate(
                                            fromRegistrationDate,
                                            DateUtils.DATE_FORMAT_yyyyMMddHHmmss,
                                            DateUtils.DATE_FORMAT_ddMMMyyyy,
                                        )
                                        tvRegistrationToDate.isEnabled = true
                                    }
                                    customRegistrationDate.endDate?.let { toRegistrationDate ->
                                        tvRegistrationToDate.text = DateUtils.convertDateTimeToDate(
                                            toRegistrationDate,
                                            DateUtils.DATE_FORMAT_yyyyMMddHHmmss,
                                            DateUtils.DATE_FORMAT_ddMMMyyyy,
                                        )
                                    }
                                }
                            }
                        }

                        // Health Condition
                        // training not yet completed
                        binding.lHealthCondition.apply {
                            root.visibility = View.VISIBLE

                            hypertensionChip.setOnCheckedChangeListener(chipListener)
                            diabetesChip.setOnCheckedChangeListener(chipListener)
                            bothChip.setOnCheckedChangeListener(chipListener)

                            customizeChipView(hypertensionChip)
                            customizeChipView(diabetesChip)
                            customizeChipView(bothChip)

                            filterModel.let {
                                hypertensionChip.isChecked = it.healthCondition == FilterEnum.HYPERTENSION.title
                                diabetesChip.isChecked = it.healthCondition == FilterEnum.DIABETES.title
                                bothChip.isChecked = it.healthCondition == FilterEnum.BOTH.title
                            }
                        }

                        // Union and Village
                        binding.lUnionVillage.apply {
                            root.visibility = View.VISIBLE

                            unionsAdapter = CustomSpinnerAdapter(requireContext())
                            villagesAdapter = CustomSpinnerAdapter(requireContext())

                            spinnerUnion.onItemSelectedListener = itemSelectedListener
                            spinnerVillage.onItemSelectedListener = itemSelectedListener

                            viewModel.getAllUnionList()
                        }
                    }

                    DefinedParams.FILTER_EQUALITY_CHECK, DefinedParams.FILTER_APPLY -> {
                        val customRegistrationDate = getRegistrationCustomDate()
                        val requestModel = FilterModel(
                            villageId = getUnionId(),
                            subVillageId = getUnionVillageId(),
                            dateRange = null,
                            customRegistrationDate = customRegistrationDate,
                            patientStatus = null,
                            registrationDate = getRegistrationDate(),
                            healthCondition = getHealthCondition(),
                            isDefaultPcFilter = true,
                            // "Searching in" upazila from My Patients; not a dialog field, so carry it over.
                            upazilaIds = filterModel.upazilaIds,
                        )
                        enableApplyBtn(requestModel, action == DefinedParams.FILTER_APPLY)
                    }

                    DefinedParams.FILTER_RESET -> {
                        binding.apply {
                            lUnionVillage.spinnerUnion.setSelection(0, true)
                            lRegistrationDate.registrationDateChipGroup.clearCheck()
                            lHealthCondition.healthConditionChipGroup.clearCheck()
                        }
                    }
                }
            }
        }
    }

    private fun filterTypeC(action: String) {
        if (CommonUtils.isNurse() ||
            CommonUtils.isHealthEducator() ||
            CommonUtils.isTeleCounselor()
        ) {
            when (action) {
                DefinedParams.FILTER_INIT_PREFILL -> {
                    if (viewModel.selectedNavTab != null && viewModel.selectedNavTab != DefinedParams.SCREENED) {
                        binding.lDateRange.apply {
                            root.visibility = View.VISIBLE

                            dailyChip.setOnCheckedChangeListener(chipListener)
                            weeklyChip.setOnCheckedChangeListener(chipListener)
                            monthlyChip.setOnCheckedChangeListener(chipListener)
                            customizeChip.setOnCheckedChangeListener(chipListener)

                            customizeChipView(dailyChip)
                            customizeChipView(weeklyChip)
                            customizeChipView(monthlyChip)
                            customizeChipView(customizeChip)

                            tvFromDate.safeClickListener(onClickListener)
                            tvToDate.safeClickListener(onClickListener)

                            tvFromDate.addTextChangedListener(fromToTextWatcher)
                            tvToDate.addTextChangedListener(fromToTextWatcher)

                            filterModel.let {
                                dailyChip.isChecked = it.dateRange == FilterEnum.DAILY.title
                                weeklyChip.isChecked = it.dateRange == FilterEnum.WEEKLY.title
                                monthlyChip.isChecked = it.dateRange == FilterEnum.MONTHLY.title
                                customizeChip.isChecked =
                                    filterModel.customDate?.startDate != null &&
                                    filterModel.customDate?.endDate != null
                                it.customDate?.let { customDate ->
                                    customDate.startDate?.let { fromDate ->
                                        tvFromDate.text = DateUtils.convertDateTimeToDate(
                                            fromDate,
                                            DateUtils.DATE_FORMAT_yyyyMMddHHmmss,
                                            DateUtils.DATE_FORMAT_ddMMMyyyy,
                                        )
                                        tvToDate.isEnabled = true
                                    }
                                    customDate.endDate?.let { toDate ->
                                        tvToDate.text = DateUtils.convertDateTimeToDate(
                                            toDate,
                                            DateUtils.DATE_FORMAT_yyyyMMddHHmmss,
                                            DateUtils.DATE_FORMAT_ddMMMyyyy,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // District & Upazila
                    if (CommonUtils.isHealthEducator() || CommonUtils.isTeleCounselor()) {
                        binding.lDivisionDistrictUpazila.apply {
                            root.visibility = View.VISIBLE

                            locationPrefill = PatientFilterByDivisionDistrictUpazila(
                                divisionId = filterModel.divisionId,
                                districtId = filterModel.districtId,
                                upazilaIds = filterModel.upazilaIds,
                            )
                            if (isLocationMandatory()) {
                                tvDivision.text = "${getString(R.string.division)} *"
                                tvDistrict.text = "${getString(R.string.district)} *"
                                tvUpazila.text = "${getString(R.string.upazila)} *"
                            }

                            divisionSpinnerAdapter = CustomSpinnerAdapter(requireContext())
                            districtSpinnerAdapter = CustomSpinnerAdapter(requireContext())
                            upazilaSpinnerAdapter = CustomSpinnerAdapter(requireContext())

                            spinnerDivision.onItemSelectedListener = itemSelectedListener
                            spinnerDistrict.onItemSelectedListener = itemSelectedListener
                            spinnerUpazila.onItemSelectedListener = itemSelectedListener

                            groupUpazila.visibility = View.GONE
                            if (CommonUtils.isTeleCounselor()) {
                                groupDistrict.visibility = View.GONE
                                viewModel.getDivisionList()
                            } else {
                                // Health Educators have a single district, so only Upazila is shown.
                                tvDivision.visibility = View.GONE
                                spinnerDivision.visibility = View.GONE
                                groupDistrict.visibility = View.GONE
                                viewModel.getHealthEducatorUpazilaList()
                            }
                        }
                    } else { // Union and Village
                        binding.lUnionVillage.apply {
                            root.visibility = View.VISIBLE

                            unionsAdapter = CustomSpinnerAdapter(requireContext())
                            villagesAdapter = CustomSpinnerAdapter(requireContext())

                            spinnerUnion.onItemSelectedListener = itemSelectedListener
                            spinnerVillage.onItemSelectedListener = itemSelectedListener

                            viewModel.getAllUnionList()
                        }
                    }

                    // Referred to
                    binding.lReferredTo.apply {
                        root.visibility = View.VISIBLE

                        ccChip.setOnCheckedChangeListener(chipListener)
                        uhcChip.setOnCheckedChangeListener(chipListener)

                        customizeChipView(ccChip)
                        customizeChipView(uhcChip)

                        filterModel.let {
                            ccChip.isChecked = it.referredSite == FilterEnum.CC.title
                            uhcChip.isChecked = it.referredSite == FilterEnum.UHC.title
                        }
                    }

                    // Remaining Attempts
                    binding.lRetryAttempts.apply {
                        root.visibility = View.VISIBLE
                        tagListCustomView = TagListCustomView(
                            requireContext(),
                            binding.lRetryAttempts.cgRetryAttempts,
                        ) { _, _, _ ->
                            enableApplyBtn()
                        }
                        isTagListCustomViewInitialized = true

                        val retryChipList = composeRetryCountItems()
                        val hm: HashMap<String, MutableList<ChipViewItemModel>> = HashMap()
                        hm[DefinedParams.REMAINING_ATTEMPTS_GROUP] = retryChipList
                        tagListCustomView.addChipItemList(
                            retryChipList,
                            populateSelectedAttempt(),
                            hm,
                        )
                    }
                    binding.lCallStatus.apply {
                        root.visibility = View.VISIBLE

                        successfulChip.text = getString(R.string.successful)
                        unsuccessfulChip.text = getString(R.string.unsuccessful)
                        successfulChip.setOnCheckedChangeListener(chipListener)
                        unsuccessfulChip.setOnCheckedChangeListener(chipListener)

                        customizeChipView(successfulChip)
                        customizeChipView(unsuccessfulChip)

                        filterModel.let {
                            successfulChip.isChecked = it.callStatus == FilterEnum.SUCCESSFUL.title
                            unsuccessfulChip.isChecked = it.callStatus == FilterEnum.UN_SUCCESSFUL.title
                        }
                    }

                    binding.lDaysSinceLastCall.apply {
                        root.visibility = View.VISIBLE
                        daysSinceLastCallTagView = TagListCustomView(
                            requireContext(),
                            cgDaysSinceLastCall,
                            true,
                        ) { _, _, _ ->
                            enableApplyBtn()
                        }
                        val items = composeDaysSinceLastCallItems()
                        daysSinceLastCallTagView.addChipItemList(
                            items,
                            items.filter { it.type == filterModel.daysSinceLastCall },
                        )
                        isDaysSinceLastCallTagViewInitialized = true
                    }

                    if (viewModel.selectedNavTab != null && viewModel.selectedNavTab != DefinedParams.SCREENED) {
                        binding.lPatientType.apply {
                            root.visibility = View.VISIBLE

                            controlledChip.text = getString(R.string.controlled)
                            uncontrolledChip.text = getString(R.string.un_controlled)
                            redRiskChip.text = getString(R.string.red_risk)
                            controlledChip.setOnCheckedChangeListener(chipListener)
                            uncontrolledChip.setOnCheckedChangeListener(chipListener)
                            redRiskChip.setOnCheckedChangeListener(chipListener)

                            customizeChipView(controlledChip)
                            customizeChipView(uncontrolledChip)
                            customizeChipView(redRiskChip)

                            filterModel.let {
                                controlledChip.isChecked = it.patientType == FilterEnum.CONTROLLED.title
                                uncontrolledChip.isChecked = it.patientType == FilterEnum.UN_CONTROLLED.title
                                redRiskChip.isChecked = it.patientType == FilterEnum.RED_RISK.title
                            }
                        }
                    }

                    binding.lDiagnosedType.apply {
                        root.visibility = View.VISIBLE
                        if (filterModel.selectedTab == DefinedParams.SCREENED) {
                            tvHealthCondition.text = getString(R.string.reason_referral)
                            hypertensionChip.text = getString(R.string.high_bp)
                            diabetesChip.text = getString(R.string.high_bg)
                        } else {
                            tvHealthCondition.text = getString(R.string.diagnosed)
                            hypertensionChip.text = getString(R.string.hypertension)
                            diabetesChip.text = getString(R.string.diabetes)
                        }
                        hypertensionChip.setOnCheckedChangeListener(chipListener)
                        diabetesChip.setOnCheckedChangeListener(chipListener)
                        bothChip.setOnCheckedChangeListener(chipListener)

                        customizeChipView(hypertensionChip)
                        customizeChipView(diabetesChip)
                        customizeChipView(bothChip)

                        val selectedFilter =
                            if (viewModel.filter?.selectedTab == DefinedParams.SCREENED) filterModel.referralReason else filterModel.diagnosisType

                        filterModel.let {
                            hypertensionChip.isChecked = selectedFilter == FilterEnum.HYPERTENSION.title
                            diabetesChip.isChecked = selectedFilter == FilterEnum.DIABETES.title
                            bothChip.isChecked = selectedFilter == FilterEnum.BOTH.title
                        }
                    }

                    binding.lRiskStatus.apply {
                        root.visibility = View.VISIBLE
                        tvCVD.text = getString(R.string.risk_status)
                        highCVDChip.text = getString(R.string.crisis)
                        highCVDChip.setOnCheckedChangeListener(chipListener)
                        mediumCVDChip.setOnCheckedChangeListener(chipListener)
                        lowCVDChip.setOnCheckedChangeListener(chipListener)

                        customizeChipView(highCVDChip)
                        customizeChipView(mediumCVDChip)
                        customizeChipView(lowCVDChip)

                        filterModel.let {
                            highCVDChip.isChecked = it.riskStatus == FilterEnum.HIGH.title
                            mediumCVDChip.isChecked = it.riskStatus == FilterEnum.NORMAL.title
                            lowCVDChip.isChecked = it.riskStatus == FilterEnum.LOW.title
                        }
                    }

                    binding.lCVDRiskCategory.apply {
                        root.visibility = View.VISIBLE
                        cvdCategoryAdapter = CustomSpinnerAdapter(requireContext())
                        spinnerCVDRisk.onItemSelectedListener = itemSelectedListener
                        loadCVDCategoryDetails()
                    }
                }

                DefinedParams.FILTER_EQUALITY_CHECK, DefinedParams.FILTER_APPLY -> {
                    val customDate = getCustomDate()
                    val divDisUpsId = getPatientFilter()
                    val requestModel = FilterModel(
                        dateRange = getDateRange(),
                        customOption = customDate?.startDate != null && customDate.endDate != null,
                        customDate = customDate,
                        villageId = getUnionId(),
                        subVillageId = getUnionVillageId(),
                        referredSite = getReferredSite(),
                        remainingAttempts = getSelectedAttempts(),
                        patientType = getPatientType(),
                        cvdRisk = getCVDCategoryId(),
                        diagnosisType = if (filterModel.selectedTab == DefinedParams.SCREENED) filterModel.diagnosisType else getDiagnosedCondition(),
                        referralReason = if (filterModel.selectedTab == DefinedParams.SCREENED) getDiagnosedCondition() else filterModel.referralReason,
                        riskStatus = getCVDRiskStatus(),
                        callStatus = getCallStatus(),
                        daysSinceLastCall = getDaysSinceLastCall(),
                        divisionId = divDisUpsId?.divisionId,
                        districtId = divDisUpsId?.districtId,
                        upazilaIds = divDisUpsId?.upazilaIds,
                    )
                    enableApplyBtn(requestModel, action == DefinedParams.FILTER_APPLY)
                }

                DefinedParams.FILTER_RESET -> {
                    binding.apply {
                        lDateRange.dataRangeChipGroup.clearCheck()
                        resetLocation()
                        lUnionVillage.spinnerUnion.setSelection(0, true)
                        lCVDRiskCategory.spinnerCVDRisk.setSelection(0, true)
                        lReferredTo.referredToChipGroup.clearCheck()
                        lDiagnosedType.healthConditionChipGroup.clearCheck()
                        lRetryAttempts.cgRetryAttempts.clearCheck()
                        lCallStatus.callStatusChipGroup.clearCheck()
                        lDaysSinceLastCall.cgDaysSinceLastCall.clearCheck()
                        lPatientType.patientTypeChipGroup.clearCheck()
                        lRiskStatus.cvdChipGroup.clearCheck()
                    }
                }
            }
        }
    }

    private fun getRegistrationDate(): String? =
        when (binding.lRegistrationDate.registrationDateChipGroup.checkedChipId) {
            R.id.todayRegistrationChip -> FilterEnum.TODAY.title
            R.id.yesterdayRegistrationChip -> FilterEnum.YESTERDAY.title
            R.id.weeklyRegistrationChip -> FilterEnum.WEEK.title
            R.id.monthlyRegistrationChip -> FilterEnum.MONTH.title
            else -> null
        }

    private fun getHealthCondition(): String? =
        when (binding.lHealthCondition.healthConditionChipGroup.checkedChipId) {
            R.id.hypertensionChip -> FilterEnum.HYPERTENSION.title
            R.id.diabetesChip -> FilterEnum.DIABETES.title
            R.id.bothChip -> FilterEnum.BOTH.title
            else -> null
        }

    private fun getUnionId(): Long? {
        val unionId: Long?
        val pos = binding.lUnionVillage.spinnerUnion.selectedItemPosition
        unionId = if (pos < 0) {
            null
        } else {
            val id = unionsAdapter
                ?.getData(binding.lUnionVillage.spinnerUnion.selectedItemPosition)
                ?.let {
                    getItemId(it)
                }
            if (id == DefinedParams.DEFAULT_SELECT_ID) null else id
        }
        return unionId
    }

    private fun getUnionVillageId(): Long? {
        val unionVillageId: Long?
        val pos = binding.lUnionVillage.spinnerVillage.selectedItemPosition
        unionVillageId = if (pos < 0) {
            null
        } else {
            val id =
                villagesAdapter
                    ?.getData(binding.lUnionVillage.spinnerVillage.selectedItemPosition)
                    ?.let {
                        getItemId(it)
                    }
            if (id == DefinedParams.DEFAULT_SELECT_ID) null else id
        }
        return unionVillageId
    }

    private fun isCustomRegistrationOption(): Boolean? = if (binding.lRegistrationDate.customizeRegistrationChip.isChecked) true else null

    private fun getRegistrationCustomDate(): CustomDate? =
        if (isCustomRegistrationOption() == true) {
            val startDate = DateUtils.convertDateTimeToDate(
                binding.lRegistrationDate.tvRegistrationFromDate.text
                    .toString(),
                DateUtils.DATE_FORMAT_ddMMMyyyy,
                DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                inUTC = true,
            )
            var endDate: String? = null
            binding.lRegistrationDate.tvRegistrationToDate.text.let {
                if (!it.isNullOrBlank()) {
                    val formattedEndDate =
                        DateUtils.changeFormat(
                            binding.lRegistrationDate.tvRegistrationToDate.text
                                .toString(),
                        )
                    endDate = DateUtils.getEndDate(
                        formattedEndDate,
                        DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                        inUTC = true,
                    )
                }
            }

            CustomDate(startDate = startDate, endDate = endDate)
        } else {
            null
        }

    private val itemSelectedListener = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(
            parent: AdapterView<*>?,
            view: View?,
            position: Int,
            id: Long,
        ) {
            when (parent?.id) {
                R.id.spinnerUnion -> {
                    if (position != 0) {
                        unionsAdapter?.getData(position)?.let {
                            viewModel.fetchVillageList(getItemId(it))
                        }
                    } else {
                        binding.lUnionVillage.apply {
                            spinnerVillage.adapter = null
                            grpVillage.visibility = View.GONE
                        }
                    }
                }

                R.id.spinnerDistrict -> {
                    // An upazila from the previous district must not stay selectable.
                    clearUpazilaSelection()
                    if (position != 0) {
                        districtSpinnerAdapter?.getData(position)?.let {
                            val districtId = getItemId(it)
                            districtId.let {
                                viewModel.getUpazilaList(districtId)
                            }
                        }
                    }
                }

                R.id.spinnerDivision -> {
                    clearDistrictSelection()
                    if (position != 0) {
                        divisionSpinnerAdapter?.getData(position)?.let {
                            viewModel.getDistrictList(getItemId(it))
                        }
                    }
                }
            }
            enableApplyBtn()
        }

        override fun onNothingSelected(parent: AdapterView<*>?) {
            // Not used
        }
    }

    private fun getItemId(selectedItem: Map<String, Any>): Long =
        if (selectedItem.containsKey(DefinedParams.ID)) {
            CommonUtils.convertType(
                selectedItem[DefinedParams.ID],
            )
        } else {
            DefinedParams.DEFAULT_SELECT_ID
        }

    private val fromToTextWatcher = object : TextWatcher {
        override fun beforeTextChanged(
            s: CharSequence?,
            start: Int,
            count: Int,
            after: Int,
        ) {
        }

        override fun onTextChanged(
            s: CharSequence?,
            start: Int,
            before: Int,
            count: Int,
        ) {
        }

        override fun afterTextChanged(s: Editable?) {
            enableApplyBtn()
        }
    }
    private val chipListener = CompoundButton.OnCheckedChangeListener { buttonView, isChecked ->
        binding.apply {
            when (buttonView.id) {
                lRegistrationDate.todayRegistrationChip.id -> {
                    changeChipView(
                        binding.lRegistrationDate.todayRegistrationChip,
                        isChecked,
                    )
                }

                lRegistrationDate.yesterdayRegistrationChip.id -> {
                    changeChipView(
                        binding.lRegistrationDate.yesterdayRegistrationChip,
                        isChecked,
                    )
                }

                lRegistrationDate.weeklyRegistrationChip.id -> {
                    changeChipView(
                        binding.lRegistrationDate.weeklyRegistrationChip,
                        isChecked,
                    )
                }

                lRegistrationDate.monthlyRegistrationChip.id -> {
                    changeChipView(
                        binding.lRegistrationDate.monthlyRegistrationChip,
                        isChecked,
                    )
                }

                lRegistrationDate.customizeRegistrationChip.id -> {
                    handleRDCustomizedView(isChecked)
                    changeChipView(binding.lRegistrationDate.customizeRegistrationChip, isChecked)
                }

                lHealthCondition.hypertensionChip.id -> {
                    changeChipView(binding.lHealthCondition.hypertensionChip, isChecked)
                }

                lHealthCondition.diabetesChip.id -> {
                    changeChipView(binding.lHealthCondition.diabetesChip, isChecked)
                }

                lHealthCondition.bothChip.id -> {
                    changeChipView(binding.lHealthCondition.bothChip, isChecked)
                }

                lDateRange.customizeChip.id -> {
                    handleFollowupCustomizedView(isChecked)
                }
            }
        }
        enableApplyBtn()
    }

    private fun handleRDCustomizedView(isChecked: Boolean) {
        binding.lRegistrationDate.apply {
            tvRegistrationFromDate.text = ""
            tvRegistrationToDate.text = ""
            tvRegistrationToDate.isEnabled = false
            clFromToDate.visibility = if (isChecked) View.VISIBLE else View.GONE
        }
    }

    private fun handleFollowupCustomizedView(isChecked: Boolean) {
        binding.lDateRange.apply {
            tvFromDate.text = ""
            tvToDate.text = ""
            tvToDate.isEnabled = false
            clFromToDate.visibility = if (isChecked) View.VISIBLE else View.GONE
        }
    }

    private fun changeChipView(
        chip: Chip,
        checked: Boolean,
    ) {
        if (checked) {
            chip.typeface = ResourcesCompat.getFont(requireContext(), R.font.inter_bold)
            chip.chipStrokeWidth = 0f
        } else {
            chip.typeface = ResourcesCompat.getFont(requireContext(), R.font.inter_regular)
            chip.chipStrokeWidth = 3f
        }
    }

    private fun customizeChipView(chip: Chip) {
        requireContext().let { context ->
            chip.chipBackgroundColor = getColorStateList(
                context.getColor(R.color.medium_blue),
                context.getColor(R.color.white),
            )
            chip.setChipBackgroundColorResource(R.color.diagnosis_confirmation_selector)
            chip.chipStrokeWidth = 3f
            chip.setTextColor(
                getColorStateList(
                    context.getColor(R.color.white),
                    context.getColor(R.color.navy_blue),
                ),
            )
            chip.chipStrokeColor = getColorStateList(
                context.getColor(R.color.medium_blue),
                context.getColor(R.color.mild_gray),
            )
        }
    }

    private fun getColorStateList(
        selectedColor: Int,
        unSelectedColor: Int,
    ): ColorStateList {
        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf(-android.R.attr.state_checked),
            intArrayOf(android.R.attr.state_selected),
            intArrayOf(-android.R.attr.state_selected),
        )
        val colors = intArrayOf(
            selectedColor,
            unSelectedColor,
            selectedColor,
            unSelectedColor,
        )
        return ColorStateList(states, colors)
    }

    private fun enableApplyBtn() {
        binding.apply {
            val customRegistrationDateRange =
                if (binding.lRegistrationDate.clFromToDate.isVisible) {
                    (
                        !binding.lRegistrationDate.tvRegistrationFromDate.text
                            .isNullOrBlank() &&
                            !binding.lRegistrationDate.tvRegistrationToDate.text
                                .isNullOrBlank()
                    )
                } else {
                    (
                        lRegistrationDate.registrationDateChipGroup.checkedChipId != -1 &&
                            lRegistrationDate.registrationDateChipGroup.checkedChipId != R.id.customizeRegistrationChip
                    )
                }

            // A mandatory location is always selected, so it counts as input only once it differs
            // from the first selection (the value Reset goes back to).
            val locationSelected = if (isLocationMandatory()) {
                isLocationChangedFromInitial()
            } else {
                spinnerAnyItemSelected(binding.lDivisionDistrictUpazila.spinnerDivision) ||
                    spinnerAnyItemSelected(binding.lDivisionDistrictUpazila.spinnerDistrict)
            }
            val anySpinnerSelected = spinnerAnyItemSelected(binding.lUnionVillage.spinnerUnion) ||
                locationSelected ||
                spinnerAnyItemSelected(binding.lCVDRiskCategory.spinnerCVDRisk)

            val anyChipGroupSelected = chipGroupAnySelected(binding.lRegistrationDate.registrationDateChipGroup) ||
                chipGroupAnySelected(binding.lDateRange.dataRangeChipGroup) ||
                chipGroupAnySelected(binding.lHealthCondition.healthConditionChipGroup) ||
                chipGroupAnySelected(binding.lPatientType.patientTypeChipGroup) ||
                chipGroupAnySelected(binding.lDiagnosedType.healthConditionChipGroup) ||
                chipGroupAnySelected(binding.lRiskStatus.cvdChipGroup) ||
                chipGroupAnySelected(binding.lReferredTo.referredToChipGroup) ||
                chipGroupAnySelected(binding.lRetryAttempts.cgRetryAttempts) ||
                chipGroupAnySelected(binding.lCallStatus.callStatusChipGroup) ||
                chipGroupAnySelected(binding.lDaysSinceLastCall.cgDaysSinceLastCall)

            val hasInputs = customRegistrationDateRange || anySpinnerSelected || anyChipGroupSelected
            coreFunction(DefinedParams.FILTER_EQUALITY_CHECK)

            btnReset.isEnabled = hasInputs
        }
    }

    private fun enableApplyBtn(
        requestModel: FilterModel,
        isSubmit: Boolean,
    ) {
        val preFillModel = getModifiedModel(filterModel)
        val currentModel = getModifiedModel(requestModel)
        val locationOk = hasRequiredLocation(requestModel)
        binding.btnApply.isEnabled = locationOk &&
            (
                preFillModel != currentModel ||
                    validateCustomDate(filterModel, requestModel) ||
                    validateRegistrationCustomDate(filterModel, requestModel)
            )

        if (isSubmit && locationOk) {
            getFilterApplyEvent()?.let { event ->
                baseViewModel.setAnalyticsData(
                    eventName = event,
                    additionalParams = mapOf(
                        AnalyticsDefinedParams.APPLIED_FILTERS to getAppliedFiltersSummary(requestModel),
                    ),
                )
            }
            filterSortInterface?.filter(requestModel)
            dismiss()
        }
    }

    private fun getFilterCloseEvent(): String? =
        when (filterModel.origin) {
            MenuConstants.MY_PATIENTS_MENU_ID.lowercase() -> AnalyticsDefinedParams.MY_PATIENTS_FILTER_CLOSE_TRIGGERED
            UIConstants.FOLLOW_UP -> "$teleSupportEventName ${AnalyticsDefinedParams.ON_CLOSE_TRIGGERED}"
            else -> null
        }

    private fun getFilterResetEvent(): String? =
        when (filterModel.origin) {
            MenuConstants.MY_PATIENTS_MENU_ID.lowercase() -> AnalyticsDefinedParams.MY_PATIENTS_FILTER_RESET_TRIGGERED
            UIConstants.FOLLOW_UP -> "$teleSupportEventName ${AnalyticsDefinedParams.ON_RESET_TRIGGERED}"
            else -> null
        }

    private fun getFilterApplyEvent(): String? =
        when (filterModel.origin) {
            MenuConstants.MY_PATIENTS_MENU_ID.lowercase() -> AnalyticsDefinedParams.MY_PATIENTS_FILTER_APPLY_TRIGGERED
            UIConstants.FOLLOW_UP -> "$teleSupportEventName ${AnalyticsDefinedParams.ON_APPLY_TRIGGERED}"
            else -> null
        }

    private fun getAppliedFiltersSummary(requestModel: FilterModel): String {
        val excludedKeys = setOf(
            "origin",
            "selectedTab",
            "isDefaultPcFilter",
            "customDate",
            "customRegistrationDate",
        )
        val appliedFilters = StringConverter
            .convertStringToMap(Gson().toJson(requestModel))
            .orEmpty()
            .filterKeys { it !in excludedKeys }
            .filterValues { value ->
                when (value) {
                    is String -> value.isNotBlank()
                    is Collection<*> -> value.isNotEmpty()
                    is Map<*, *> -> value.isNotEmpty()
                    else -> true
                }
            }

        return if (appliedFilters.isEmpty()) {
            "No filters applied"
        } else {
            appliedFilters.entries.joinToString(", ") { (key, value) -> "$key=$value" }
        }
    }

    override fun onAttach(context: android.content.Context) {
        super.onAttach(context)
        val parent = parentFragment
        filterSortInterface = if (parent is FilterSortInterface) {
            parent
        } else if (context is FilterSortInterface) {
            context
        } else {
            throw RuntimeException()
        }
    }

    private fun validateRegistrationCustomDate(
        filterModel: FilterModel,
        requestModel: FilterModel,
    ): Boolean =
        if (binding.lRegistrationDate.customizeRegistrationChip.isChecked) {
            val hasValidDate =
                !requestModel.customRegistrationDate?.startDate.isNullOrBlank() && !requestModel.customRegistrationDate?.endDate.isNullOrBlank()
            if (hasValidDate) {
                checkDate(
                    filterModel.customRegistrationDate,
                    requestModel.customRegistrationDate,
                )
            } else {
                false
            }
        } else {
            checkDate(filterModel.customRegistrationDate, requestModel.customRegistrationDate)
        }

    private fun validateCustomDate(
        filterModel: FilterModel,
        requestModel: FilterModel,
    ): Boolean = checkDate(filterModel.customDate, requestModel.customDate)

    private fun checkDate(
        preFillDate: CustomDate?,
        requestDate: CustomDate?,
    ): Boolean {
        val startDate1 = preFillDate?.startDate
        val endDate1 = preFillDate?.endDate

        val startDate2 = requestDate?.startDate
        val endDate2 = requestDate?.endDate

        val isNew =
            startDate1.isNullOrBlank() && endDate1.isNullOrBlank() && !startDate2.isNullOrBlank() && !endDate2.isNullOrBlank()

        val isClear =
            !startDate1.isNullOrBlank() && !endDate1.isNullOrBlank() && startDate2.isNullOrBlank() && endDate2.isNullOrBlank()

        if (isNew || isClear) return true

        val dataOnBoth =
            !startDate1.isNullOrBlank() && !startDate2.isNullOrBlank() && !endDate1.isNullOrBlank() && !endDate2.isNullOrBlank()

        if (dataOnBoth) return startDate1 != startDate2 || endDate1 != endDate2

        return false
    }

    /**
     * True for roles that must pick a location before Tele Support opens (Health Educator and
     * Tele-counselor). Their Division/District/Upazila can be changed here but never left blank.
     */
    private fun isLocationMandatory(): Boolean = filterModel.origin == UIConstants.FOLLOW_UP && viewModel.teleSupportLocation != null

    /**
     * Health Educator needs upazila; Tele-counselor also needs division and district.
     */
    private fun hasRequiredLocation(model: FilterModel): Boolean =
        !isLocationMandatory() ||
            (
                !model.upazilaIds.isNullOrEmpty() &&
                    (!CommonUtils.isTeleCounselor() || (model.divisionId != null && model.districtId != null))
            )

    private fun isLocationChangedFromInitial(): Boolean {
        val initial = viewModel.teleSupportLocation ?: return false
        val current = getPatientFilter()
        return current?.divisionId != initial.divisionId ||
            current?.districtId != initial.districtId ||
            current?.upazilaIds != initial.upazilaIds
    }

    /**
     * Puts Division/District/Upazila back to the location chosen before Tele Support opened.
     * Roles without a mandatory location just clear the dropdowns.
     */
    private fun resetLocation() {
        val initial = viewModel.teleSupportLocation
        if (!isLocationMandatory() || initial == null) {
            binding.lDivisionDistrictUpazila.spinnerDivision.setSelection(0, true)
            binding.lDivisionDistrictUpazila.spinnerDistrict.setSelection(0, true)
            return
        }
        locationPrefill = initial
        if (CommonUtils.isTeleCounselor()) {
            clearDistrictSelection()
            viewModel.getDivisionList()
        } else {
            clearUpazilaSelection()
            viewModel.getHealthEducatorUpazilaList()
        }
    }

    private fun getModifiedModel(requestModel: FilterModel): FilterModel =
        requestModel.copy(
            origin = null,
            selectedTab = null,
            customOption = null,
            customDate = null,
        )

    private val onClickListener = View.OnClickListener { v ->
        when (v?.id) {
            R.id.ivClose -> {
                getFilterCloseEvent()?.let { baseViewModel.setAnalyticsData(eventName = it) }
                dismiss()
            }

            R.id.btnApply -> {
                coreFunction(DefinedParams.FILTER_APPLY)
            }

            R.id.btnReset -> {
                getFilterResetEvent()?.let { baseViewModel.setAnalyticsData(eventName = it) }
                coreFunction(DefinedParams.FILTER_RESET)
            }

            R.id.tvRegistrationFromDate -> {
                showDatePickerDialog(
                    true,
                    binding.lRegistrationDate.tvRegistrationFromDate.text
                        ?.toString(),
                    binding.lRegistrationDate.tvRegistrationFromDate,
                    binding.lRegistrationDate.tvRegistrationToDate,
                )
            }

            R.id.tvRegistrationToDate -> {
                showDatePickerDialog(
                    false,
                    binding.lRegistrationDate.tvRegistrationToDate.text
                        ?.toString(),
                    binding.lRegistrationDate.tvRegistrationFromDate,
                    binding.lRegistrationDate.tvRegistrationToDate,
                )
            }

            R.id.tvFromDate -> {
                showDatePickerDialog(
                    true,
                    binding.lDateRange.tvFromDate.text
                        ?.toString(),
                    binding.lDateRange.tvFromDate,
                    binding.lDateRange.tvToDate,
                )
            }

            R.id.tvToDate -> {
                showDatePickerDialog(
                    false,
                    binding.lDateRange.tvFromDate.text
                        ?.toString(),
                    binding.lDateRange.tvFromDate,
                    binding.lDateRange.tvToDate,
                )
            }
        }
    }

    private fun showDatePickerDialog(
        isFromDate: Boolean,
        text: String?,
        tvFromDate: AppCompatTextView,
        tvToDate: AppCompatTextView,
    ) {
        var yearMonthDate: Triple<Int?, Int?, Int?>? = null
        if (!text.isNullOrBlank()) {
            yearMonthDate = DateUtils.getYearMonthAndDate(text, DateUtils.getDateDDMMMYYYY())
        }
        val minMaxDate = getMinDate(isFromDate, tvFromDate, tvToDate)
        ViewUtil.showDatePicker(
            context = requireContext(),
            maxDate = minMaxDate.second,
            minDate = minMaxDate.first,
            date = yearMonthDate,
            cancelCallBack = { },
        ) { _, year, month, dayOfMonth ->
            DateUtils
                .convertDateFormat(
                    "$dayOfMonth/$month/$year",
                    DateUtils.DATE_ddMMyyyy,
                    DateUtils.DATE_FORMAT_ddMMMyyyy,
                ).let { stringDate ->
                    if (isFromDate) {
                        tvFromDate.text = stringDate
                        tvToDate.isEnabled = true
                    } else {
                        tvToDate.text = stringDate
                    }
                }
        }
    }

    private fun getMinDate(
        isFromDate: Boolean,
        tvFromDate: AppCompatTextView,
        tvToDate: AppCompatTextView,
    ): Pair<Long?, Long?> {
        val fromDate = tvFromDate.text?.toString()
        val toDate = tvToDate.text?.toString()
        val minCalenderInstance = Calendar.getInstance()
        minCalenderInstance.set(2000, Calendar.JANUARY, 1)
        return if (isFromDate) {
            if (!toDate.isNullOrBlank()) {
                Pair(
                    minCalenderInstance.timeInMillis,
                    DateUtils.convertDateToLong(toDate, DateUtils.DATE_FORMAT_ddMMMyyyy),
                )
            } else {
                Pair(minCalenderInstance.timeInMillis, System.currentTimeMillis())
            }
        } else {
            if (!fromDate.isNullOrBlank()) {
                Pair(
                    DateUtils.convertDateToLong(fromDate, DateUtils.DATE_FORMAT_ddMMMyyyy),
                    System.currentTimeMillis(),
                )
            } else {
                Pair(minCalenderInstance.timeInMillis, System.currentTimeMillis())
            }
        }
    }

    private fun composeRetryCountItems(): MutableList<ChipViewItemModel> {
        val remainingAttempt = 3L
        return (1L..remainingAttempt).map { ChipViewItemModel(id = it, name = it.toString()) }.toMutableList()
    }

    private fun populateSelectedAttempt(): List<ChipViewItemModel>? = filterModel.remainingAttempts?.map { ChipViewItemModel(id = it.toLong(), it.toString()) }

    private fun composeDaysSinceLastCallItems(): List<ChipViewItemModel> =
        listOf(
            ChipViewItemModel(
                name = "=10 days",
                type = FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_EQ_10,
            ),
            ChipViewItemModel(
                name = ">10 days",
                type = FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_GT_10,
            ),
            ChipViewItemModel(
                name = "<10 days",
                type = FollowUpDefinedParams.DAYS_SINCE_LAST_CALL_LT_10,
            ),
        )

    private fun getDaysSinceLastCall(): String? =
        if (isDaysSinceLastCallTagViewInitialized) {
            daysSinceLastCallTagView
                .getSelectedTags()
                .firstOrNull()
                ?.type
        } else {
            null
        }

    override fun onDestroyView() {
        isTagListCustomViewInitialized = false
        isDaysSinceLastCallTagViewInitialized = false
        super.onDestroyView()
    }

    private fun loadCVDCategoryDetails() {
        val mapList = ArrayList<Map<String, Any>>()
        mapList.add(
            0,
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.DEFAULT_ID_LABEL,
                DefinedParams.ID to "-1",
                DefinedParams.VALUE to "-1",
            ),
        )
        mapList.add(
            1,
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.CVD_CATEGORY_1,
                DefinedParams.ID to DefinedParams.CVD_CATEGORY_1,
                DefinedParams.VALUE to FilterEnum.VERY_LOW.title,
            ),
        )
        mapList.add(
            2,
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.CVD_CATEGORY_2,
                DefinedParams.ID to DefinedParams.CVD_CATEGORY_2,
                DefinedParams.VALUE to FilterEnum.LOW_SMALL.title,
            ),
        )
        mapList.add(
            3,
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.CVD_CATEGORY_3,
                DefinedParams.ID to DefinedParams.CVD_CATEGORY_3,
                DefinedParams.VALUE to FilterEnum.MODERATE.title,
            ),
        )
        mapList.add(
            4,
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.CVD_CATEGORY_4,
                DefinedParams.ID to DefinedParams.CVD_CATEGORY_4,
                DefinedParams.VALUE to FilterEnum.HIGH_SMALL.title,
            ),
        )
        mapList.add(
            5,
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.CVD_CATEGORY_5,
                DefinedParams.ID to DefinedParams.CVD_CATEGORY_5,
                DefinedParams.VALUE to FilterEnum.VERY_HIGH.title,
            ),
        )
        cvdCategoryAdapter?.setData(mapList)
        binding.lCVDRiskCategory.spinnerCVDRisk.adapter = cvdCategoryAdapter

        filterModel.cvdRisk?.let { cvdValue ->
            mapList.let { list ->
                val index = list.indexOfFirst { map ->
                    map.containsKey(DefinedParams.VALUE) && map[DefinedParams.VALUE] != null && map[DefinedParams.VALUE] == cvdValue
                }
                binding.lCVDRiskCategory.spinnerCVDRisk.setSelection(index, true)
            }
        }
    }

    private fun isCustomOption(): Boolean? = if (binding.lDateRange.customizeChip.isChecked) true else null

    private fun getCustomDate(): CustomDate? =
        if (isCustomOption() == true) {
            val startDate = DateUtils.convertDateTimeToDate(
                binding.lDateRange.tvFromDate.text
                    .toString(),
                DateUtils.DATE_FORMAT_ddMMMyyyy,
                DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                inUTC = true,
            )
            var endDate: String? = null
            binding.lDateRange.tvToDate.text.let {
                if (!it.isNullOrBlank()) {
                    val formattedEndDate =
                        DateUtils.changeFormat(
                            binding.lDateRange.tvToDate.text
                                .toString(),
                        )
                    endDate = DateUtils.getEndDate(
                        formattedEndDate,
                        DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                        inUTC = true,
                    )
                }
            }

            CustomDate(startDate = startDate, endDate = endDate)
        } else {
            null
        }

    private fun getPatientFilter(): PatientFilterByDivisionDistrictUpazila? =
        if (CommonUtils.isTeleCounselor()) {
            val divisionId = getSpinnerItemId(binding.lDivisionDistrictUpazila.spinnerDivision, divisionSpinnerAdapter)
            if (divisionId != null) {
                PatientFilterByDivisionDistrictUpazila(
                    divisionId = divisionId,
                    districtId = getSpinnerItemId(binding.lDivisionDistrictUpazila.spinnerDistrict, districtSpinnerAdapter),
                    upazilaIds = getSpinnerItemId(binding.lDivisionDistrictUpazila.spinnerUpazila, upazilaSpinnerAdapter)?.let { listOf(it) },
                )
            } else {
                null
            }
        } else if (CommonUtils.isHealthEducator()) {
            val upazilaId = getSpinnerItemId(binding.lDivisionDistrictUpazila.spinnerUpazila, upazilaSpinnerAdapter)
            if (upazilaId != null) {
                PatientFilterByDivisionDistrictUpazila(
                    upazilaIds = listOf(upazilaId),
                )
            } else {
                null
            }
        } else {
            null
        }

    private fun getSpinnerItemId(
        spinner: AppCompatSpinner,
        adapter: CustomSpinnerAdapter?,
    ): Long? {
        if (spinner.selectedItemPosition < 0) {
            return null
        }

        val itemId = adapter
            ?.getData(spinner.selectedItemPosition)
            ?.let { getItemId(it) }
            ?: DefinedParams.DEFAULT_SELECT_ID

        return itemId.takeIf { it != DefinedParams.DEFAULT_SELECT_ID }
    }

    private fun getDateRange(): String? =
        when (binding.lDateRange.dataRangeChipGroup.checkedChipId) {
            R.id.dailyChip -> FilterEnum.DAILY.title
            R.id.weeklyChip -> FilterEnum.WEEKLY.title
            R.id.monthlyChip -> FilterEnum.MONTHLY.title
            else -> null
        }

    private fun getReferredSite(): String? =
        when (binding.lReferredTo.referredToChipGroup.checkedChipId) {
            R.id.ccChip -> FilterEnum.CC.title
            R.id.uhcChip -> FilterEnum.UHC.title
            else -> null
        }

    private fun getSelectedAttempts(): List<Int>? =
        if (isTagListCustomViewInitialized) {
            tagListCustomView
                .getSelectedTags()
                .takeIf { it.isNotEmpty() }
                ?.map { it.id?.toInt() ?: -1 }
        } else {
            null
        }

    private fun getPatientType(): String? =
        when (binding.lPatientType.patientTypeChipGroup.checkedChipId) {
            R.id.controlledChip -> FilterEnum.CONTROLLED.title
            R.id.uncontrolledChip -> FilterEnum.UN_CONTROLLED.title
            R.id.redRiskChip -> FilterEnum.RED_RISK.title
            else -> null
        }

    private fun getCVDCategoryId(): String? {
        val categoryId: String?
        val pos = binding.lCVDRiskCategory.spinnerCVDRisk.selectedItemPosition
        categoryId = if (pos < 0) {
            null
        } else {
            val id =
                cvdCategoryAdapter
                    ?.getData(binding.lCVDRiskCategory.spinnerCVDRisk.selectedItemPosition)
                    ?.let {
                        getItemName(it)
                    }
            if (id == "-1") null else id
        }
        return categoryId
    }

    private fun getItemName(selectedItem: Map<String, Any>): String =
        if (selectedItem.containsKey(DefinedParams.VALUE) && selectedItem[DefinedParams.VALUE] is String) {
            selectedItem[DefinedParams.VALUE] as String
        } else {
            "-1"
        }

    private fun getDiagnosedCondition(): String? =
        when (binding.lDiagnosedType.healthConditionChipGroup.checkedChipId) {
            R.id.hypertensionChip -> FilterEnum.HYPERTENSION.title
            R.id.diabetesChip -> FilterEnum.DIABETES.title
            R.id.bothChip -> FilterEnum.BOTH.title
            else -> null
        }

    private fun getCVDRiskStatus(): String? =
        when (binding.lRiskStatus.cvdChipGroup.checkedChipId) {
            R.id.highCVDChip -> FilterEnum.HIGH.title
            R.id.mediumCVDChip -> FilterEnum.NORMAL.title
            R.id.lowCVDChip -> FilterEnum.LOW.title
            else -> null
        }

    private fun getCallStatus(): String? =
        when (binding.lCallStatus.callStatusChipGroup.checkedChipId) {
            R.id.successfulChip -> FilterEnum.SUCCESSFUL.title
            R.id.unsuccessfulChip -> FilterEnum.UN_SUCCESSFUL.title
            else -> null
        }

    private fun loadDistrictList(data: List<DistrictEntity>?) {
        val list = ArrayList<Map<String, Any>>()
        list.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.DEFAULT_ID_LABEL,
                DefinedParams.ID to DefinedParams.DEFAULT_SELECT_ID,
            ),
        )
        data?.forEach { site ->
            convertUnionModelToMap(site)?.let {
                list.add(it)
            }
        }
        districtSpinnerAdapter?.setData(list)
        binding.lDivisionDistrictUpazila.apply {
            spinnerDistrict.adapter = districtSpinnerAdapter
            groupDistrict.visibility = View.VISIBLE
        }

        locationPrefill?.districtId?.let { districtId ->
            val index = list.indexOfFirst { map ->
                map.containsKey(DefinedParams.ID) && map[DefinedParams.ID] != null && CommonUtils.convertType(
                    map[DefinedParams.ID],
                ) == districtId
            }
            if (index > 0) {
                binding.lDivisionDistrictUpazila.spinnerDistrict.setSelection(index, true)
            }
        }
    }

    private fun loadDivisionList(data: List<DivisionEntity>?) {
        val list = ArrayList<Map<String, Any>>()
        list.add(
            hashMapOf(
                DefinedParams.NAME to DefinedParams.DEFAULT_ID_LABEL,
                DefinedParams.ID to DefinedParams.DEFAULT_SELECT_ID,
            ),
        )
        data?.forEach { division ->
            convertUnionModelToMap(division)?.let(list::add)
        }
        divisionSpinnerAdapter?.setData(list)
        binding.lDivisionDistrictUpazila.spinnerDivision.adapter = divisionSpinnerAdapter

        locationPrefill?.divisionId?.let { divisionId ->
            val index = list.indexOfFirst { map ->
                map[DefinedParams.ID]?.let { CommonUtils.convertType(it) } == divisionId
            }
            if (index > 0) {
                binding.lDivisionDistrictUpazila.spinnerDivision.setSelection(index, true)
            }
        }
    }

    private fun clearDistrictSelection() {
        binding.lDivisionDistrictUpazila.apply {
            spinnerDistrict.adapter = null
            groupDistrict.visibility = View.GONE
        }
        clearUpazilaSelection()
    }

    private fun clearUpazilaSelection() {
        binding.lDivisionDistrictUpazila.apply {
            spinnerUpazila.adapter = null
            groupUpazila.visibility = View.GONE
        }
    }

    private fun loadDistrictUpazilaList(data: List<ChiefDomEntity>?) {
        val list = ArrayList<Map<String, Any>>()
        list.add(
            hashMapOf<String, Any>(
                DefinedParams.NAME to DefinedParams.DEFAULT_ID_LABEL,
                DefinedParams.ID to DefinedParams.DEFAULT_SELECT_ID,
            ),
        )
        data?.forEach { site ->
            convertUnionModelToMap(site)?.let {
                list.add(it)
            }
        }
        upazilaSpinnerAdapter?.setData(list)
        binding.lDivisionDistrictUpazila.apply {
            spinnerUpazila.adapter = upazilaSpinnerAdapter
            groupUpazila.visibility = View.VISIBLE
        }

        locationPrefill?.let { pf ->
            if (!pf.upazilaIds.isNullOrEmpty()) {
                val index = list.indexOfFirst { map ->
                    map.containsKey(DefinedParams.ID) && map[DefinedParams.ID] != null && CommonUtils.convertType(
                        map[DefinedParams.ID],
                    ) == pf.upazilaIds.first()
                }
                if (index > 0) {
                    binding.lDivisionDistrictUpazila.spinnerUpazila.setSelection(index, true)
                }
            }
        }
    }

    private fun spinnerAnyItemSelected(spinner: Spinner): Boolean =
        spinner.selectedItem != null &&
            spinner.selectedItem.toString() != DefinedParams.DEFAULT_ID_LABEL

    private fun chipGroupAnySelected(chipGroup: ChipGroup): Boolean = chipGroup.checkedChipIds.isNotEmpty()

    override fun getUserJourney(): String? =
        when (filterModel.origin) {
            MenuConstants.MY_PATIENTS_MENU_ID.lowercase() -> AnalyticsDefinedParams.MY_PATIENTS_FILTER_DIALOG
            UIConstants.FOLLOW_UP -> "$teleSupportEventName ${AnalyticsDefinedParams.DIALOG}"
            else -> null
        }
}
