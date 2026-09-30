package org.medtroniclabs.uhis.ui.patientEdit.fragment

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.text.SpannableStringBuilder
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.core.text.color
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DateUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.EntityMapper
import org.medtroniclabs.uhis.common.FormAutofill
import org.medtroniclabs.uhis.common.RoleConstant
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.common.qrscanner.QRScanContract
import org.medtroniclabs.uhis.common.qrscanner.QRScanResult
import org.medtroniclabs.uhis.common.qrscanner.QRScannerActivity
import org.medtroniclabs.uhis.data.LocalSpinnerResponse
import org.medtroniclabs.uhis.data.model.RecommendedDosageListModel
import org.medtroniclabs.uhis.data.offlinesync.model.ProvenanceDto
import org.medtroniclabs.uhis.databinding.FragmentNcdPatientEditBinding
import org.medtroniclabs.uhis.formgeneration.FormGenerator
import org.medtroniclabs.uhis.formgeneration.config.ViewType
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.formgeneration.listener.FormEventListener
import org.medtroniclabs.uhis.formgeneration.model.FormLayout
import org.medtroniclabs.uhis.formgeneration.ui.FormResultComposer
import org.medtroniclabs.uhis.formgeneration.utility.CheckBoxDialog
import org.medtroniclabs.uhis.formgeneration.utility.CustomSpinnerAdapter
import org.medtroniclabs.uhis.mappingkey.MemberRegistration
import org.medtroniclabs.uhis.mappingkey.Screening
import org.medtroniclabs.uhis.model.PatientListRespModel
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.BaseFragment
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams
import org.medtroniclabs.uhis.ui.dialog.GeneralSuccessDialog
import org.medtroniclabs.uhis.ui.patient.UIConstants
import org.medtroniclabs.uhis.ui.patientEdit.NCDPatientEditActivity
import org.medtroniclabs.uhis.ui.patientEdit.viewModel.NCDFormViewModel
import org.medtroniclabs.uhis.ui.patientEdit.viewModel.NCDPatientEditViewModel
import org.medtroniclabs.uhis.ui.patientEdit.viewModel.NCDPatientEditViewModel.Companion.UNION_FIELD
import org.medtroniclabs.uhis.ui.patientEdit.viewModel.NCDPatientEditViewModel.Companion.VILLAGE_FIELD
import org.medtroniclabs.uhis.ui.patientEdit.viewModel.PatientDetailViewModel
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams as FormDefinedParams

@AndroidEntryPoint
class NCDPatientEditFragment : BaseFragment<FragmentNcdPatientEditBinding>(), FormEventListener, View.OnClickListener {
    private val viewModel: NCDPatientEditViewModel by activityViewModels()
    private val patientViewModel: PatientDetailViewModel by activityViewModels()
    private val ncdFormViewModel: NCDFormViewModel by activityViewModels()
    private lateinit var formGenerator: FormGenerator

    private var isFormResolved = false
    private var isPatientResolved = false
    private var nurseLocationLoaded = false
    private var pendingUnionId: Long? = null
    private var pendingVillageId: Long? = null

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentNcdPatientEditBinding = FragmentNcdPatientEditBinding.inflate(inflater, container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.prefetchNationalIds()
        initializeFormBuilder()
        attachObserver()
        setListener()
    }

    private fun setListener() {
        binding.actionButton.safeClickListener(this)
    }

    private fun initializeFormBuilder() {
        formGenerator = FormGenerator(
            requireContext(),
            binding.llForm,
            this,
            binding.scrollView,
            translate = SecuredPreference.getIsTranslationEnabled(),
        ) { map, id ->
            when (id) {
                HEIGHT_FIELD, WEIGHT_FIELD -> renderBmi(map)
                IDENTITY_TYPE_FIELD -> onIdentityTypeSelected(map[id] as? String)
            }
        }
        ncdFormViewModel.getFormFromAsset(requireContext(), REGISTRATION_FORM_ASSET)
    }

    private fun attachObserver() {
        // Keep the loader on screen from entry until BOTH the form layout and the patient details
        // have resolved. The two fetches share one loader, so hiding it as soon as the faster one
        // finishes would flash an empty/half-built form; gate the hide behind both completing.
        showProgress()
        ncdFormViewModel.ncdFormResponse.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showProgress()
                }

                ResourceState.ERROR -> {
                    isFormResolved = true
                    hideLoaderWhenReady()
                }

                ResourceState.SUCCESS -> {
                    resourceState.data?.let { list ->
                        val data =
                            list.filter { it.viewType != ViewType.VIEW_TYPE_FORM_CARD_FAMILY && it.isEditable }
                        binding.actionButton.visibility = View.VISIBLE
                        binding.actionButton.isEnabled = data.isNotEmpty()
                        formGenerator.populateEditableViews(list)
                        patientViewModel.patientDetailsLiveData.value?.data?.let { patient ->
                            prefillPatientFields(patient)
                        }
                    }
                    isFormResolved = true
                    hideLoaderWhenReady()
                }
            }
        }

        patientViewModel.patientDetailsLiveData.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showProgress()
                }

                ResourceState.ERROR -> {
                    isPatientResolved = true
                    hideLoaderWhenReady()
                }

                ResourceState.SUCCESS -> {
                    resourceState.data?.let { prefillPatientFields(it) }
                    isPatientResolved = true
                    hideLoaderWhenReady()
                }
            }
        }
        viewModel.updatePatientMap.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showProgress()
                }

                ResourceState.ERROR -> {
                    hideProgress()
                    resourceState.message?.let {
                        showErrorDialog(
                            getString(R.string.error),
                            it,
                        )
                    }
                }

                ResourceState.SUCCESS -> {
                    hideProgress()
                    showSuccessDialog()
                }
            }
        }

        viewModel.unionListResponse.observe(viewLifecycleOwner, ::onUnionListLoaded)
        viewModel.villageListResponse.observe(viewLifecycleOwner, ::onVillageListLoaded)

        viewModel.qrCodeValidationResult.observe(viewLifecycleOwner) { resourceState ->
            when (resourceState.state) {
                ResourceState.SUCCESS -> {
                    resourceState.data?.let { data ->
                        if (data.status && data.qrCode != null) {
                            formGenerator.showQRScannedText(data.qrCode!!, FormDefinedParams.QR_CODE)
                        } else {
                            formGenerator.showErrorQRScanned(FormDefinedParams.QR_CODE)
                        }
                    }
                }

                else -> {
                    resourceState.message?.let { message ->
                        formGenerator.showErrorQRScanned(FormDefinedParams.QR_CODE, getString(R.string.invalid_qr_message))
                    } ?: kotlin.run {
                        formGenerator.showErrorQRScanned(FormDefinedParams.QR_CODE)
                    }
                }
            }
        }
    }

    /** Hides the shared entry loader only once the form layout and patient details have both resolved. */
    private fun hideLoaderWhenReady() {
        if (isFormResolved && isPatientResolved) {
            hideProgress()
        }
    }

    private fun showSuccessDialog() {
        GeneralSuccessDialog
            .newInstance(
                getString(R.string.patient_details),
                getString(R.string.patient_detail_updated_successfully),
                okayButton = getString(R.string.done),
                callback = {
                    if (activity is NCDPatientEditActivity) {
                        activity?.apply {
                            setResult(Activity.RESULT_OK, intent)
                            finish()
                        }
                    } else {
                        (activity as BaseActivity).redirectToHome()
                    }
                },
            ).show(childFragmentManager, GeneralSuccessDialog.TAG)
    }

    private var resultLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data: Intent? = result.data
                data?.let { resultIntent ->
                }
            }
        }

    override fun onRenderingComplete() {
    }

    override fun onUpdateInstruction(
        id: String,
        selectedId: Any?,
    ) {
    }

    override fun onInformationHandling(
        id: String,
        noOfDays: Int,
        enteredDays: Int?,
        resultMap: HashMap<String, Any>?,
    ) {
    }

    override fun onAgeCheckForPregnancy() {
    }

    override fun handleMandatoryCondition(formLayout: FormLayout?) {
    }

    override fun onAgeUpdateListener(
        age: Int,
        serverData: List<FormLayout>?,
        resultHashMap: HashMap<String, Any>,
    ) {
    }

    override fun onQRScanRequested() {
        try {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_DENIED
            ) {
                cameraPermission.launch(Manifest.permission.CAMERA)
            } else {
                startScanning()
            }
        } catch (e: Exception) {
            // Ignore: scanner could not be launched
        }
    }

    private val cameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                startScanning()
            }
        }

    private val qrScanLauncher =
        registerForActivityResult(QRScanContract()) { result ->
            result.resultString?.let {
                viewModel.validateQRCode(requireContext(), result.resultString)
            }
        }

    private fun startScanning() {
        qrScanLauncher.launch(
            Intent(requireContext(), QRScannerActivity::class.java).apply {
                putExtra(QRScanResult.REQUEST_FROM, UIConstants.SCREENING_UNIQUE_ID)
            },
        )
    }

    override fun onPopulate(targetId: String) {
    }

    override fun loadLocalCache(
        id: String,
        localDataCache: Any,
        selectedParent: Long?,
    ) {
        if (id != VILLAGE_FIELD || selectedParent == null) return
        if (selectedParent != pendingUnionId) {
            pendingVillageId = null
        }
        viewModel.loadVillages(selectedParent)
    }

    override fun onCheckBoxDialogueClicked(
        id: String,
        formLayout: FormLayout,
        resultMap: Any?,
    ) {
        CheckBoxDialog
            .newInstance(id, resultMap) { map ->
                formGenerator.validateCheckboxDialogue(id, formLayout, map)
            }.show(childFragmentManager, CheckBoxDialog.TAG)
    }

    override fun onInstructionClicked(
        id: String,
        title: String,
        informationList: ArrayList<String>?,
        description: String?,
        dosageListModel: ArrayList<RecommendedDosageListModel>?,
    ) {
    }

    override fun onFormSubmit(
        resultMap: HashMap<String, Any>?,
        serverData: List<FormLayout>?,
    ) {
        if (formGenerator.isViewVisible(IDENTITY_VALUE_FIELD)) {
            val identityValue = resultMap?.get(IDENTITY_VALUE_FIELD) as? String
            val identityType = resultMap?.get(IDENTITY_TYPE_FIELD) as? String

            val originalIdentityValue =
                patientViewModel.patientDetailsLiveData.value
                    ?.data
                    ?.identityValue
            if (MemberRegistration.IdType.NATIONAL_ID.value == identityType &&
                identityValue != originalIdentityValue &&
                viewModel.nationalIdsSet.contains(identityValue)
            ) {
                formGenerator.showErrorAndScrollTo(IDENTITY_VALUE_FIELD, getString(R.string.national_id_already_exists))
                return
            }
        }

        val map = HashMap<String, Any>()
        if (resultMap != null) {
            CommonUtils.ensurePhoneNumberCategoryIfMissing(
                resultMap,
                FormDefinedParams.PHONE_NUMBER_CATEGORY,
            )
            // The form emits a flat result map, but the backend EnrollmentRequestDTO expects the
            // answers grouped by their `family` into top-level siblings (bioData, bioMetrics,
            // patientHealthHistory, ...). Reuse the same grouping the enrollment flow applies so
            // every family is nested correctly instead of being flattened into bioData.
            map.putAll(groupResultByFamily(resultMap, serverData))
        }
        map[DefinedParams.HealthFacilityFhirId] = SecuredPreference.getOrganizationFhirId()
        // memberReference = member FHIR id (data.id), patientReference = patient FHIR id
        // (data.patientId). Prefer the loaded patient details (authoritative, matches the NCD
        // medical-review flow); fall back to the intent extras only if the details are missing.
        val memberReference = patientViewModel.getPatientMemberId()
        val patientReference = patientViewModel.getPatientFHIRId()
        memberReference?.let { map[AssessmentDefinedParams.memberReference] = it }
        patientReference?.let { map[AssessmentDefinedParams.patientReference] = it }
        map[DefinedParams.Provenance] = ProvenanceDto()
        if (connectivityManager.isNetworkAvailable()) {
            viewModel.ncdUpdatePatientDetail(map)
        } else {
            (activity as? BaseActivity)?.showErrorDialogue(
                getString(R.string.error),
                getString(R.string.no_internet_error),
                isNegativeButtonNeed = false,
            ) {}
        }
    }

    override fun onClick(view: View) {
        when (view.id) {
            binding.actionButton.id -> {
                formGenerator.formSubmitAction(view)
            }
        }
    }

    /**
     * Patient details API returns `houseHoldNumber`; the edit form field id is `houseNumber`.
     */
    private fun prefillPatientFields(model: PatientListRespModel) {
        FormAutofill.start(requireContext(), formGenerator, model)
        prefillHouseNumber(model)
        prefillCommunityFields(model)
        applyNurseLocationFields(model)
    }

    private fun prefillHouseNumber(model: PatientListRespModel) {
        model.houseHoldNumber?.takeIf { it.isNotBlank() }?.let {
            setEditTextValue(HOUSE_NUMBER_FIELD, it)
        }
    }

    /**
     * Generic [FormAutofill] only handles plain string EditText/Spinner and string single-selections.
     * The community edit form ([REGISTRATION_FORM_ASSET]) also carries field types that need explicit
     * prefill: the Date of Birth ([ViewType.VIEW_TYPE_FORM_AGE_OR_DOB]), numeric height/weight, and the
     * boolean Yes/No single-selections (smoking). This fills those from the patient details.
     */
    private fun prefillCommunityFields(model: PatientListRespModel) {
        prefillIdentityFields(model)
        model.gender?.let { selectSingleOption(it, GENDER_FIELD) }
        model.isPregnant?.let { selectSingleOption(it.toString(), IS_PREGNANT_FIELD) }
        (model.birthDate ?: model.dateOfBirth)?.let { prefillDateOfBirth(it) }
        numberToInput(model.height)?.let { setEditTextValue(HEIGHT_FIELD, it) }
        numberToInput(model.weight)?.let { setEditTextValue(WEIGHT_FIELD, it) }
        model.isRegularSmoker?.let {
            selectSingleOption(if (it) DefinedParams.YES else DefinedParams.NO, IS_REGULAR_SMOKER_FIELD)
        }
        model.patientHealthHistory?.let { history ->
            history.heartAttack?.let { selectSingleOption(it, HEART_ATTACK_FIELD) }
            history.stroke?.let { selectSingleOption(it, STROKE_FIELD) }
            history.kidneyDisease?.let { selectSingleOption(it, KIDNEY_DISEASE_FIELD) }
            history.copd?.let { selectSingleOption(it, COPD_FIELD) }
        }
        // QR is mandatory at enrollment, so an existing patient already has one linked. The
        // patient-details API doesn't return the value, so show the linked state (re-scan stays
        // available) without seeding a value that would overwrite the link on submit.
        formGenerator.markQrAlreadyLinked(FormDefinedParams.QR_CODE)
    }

    /**
     * Prefills identity fields and locks them only when both ID type (NID/BRN) and value are present.
     * Otherwise both fields stay editable so the nurse can complete missing data.
     */
    private fun prefillIdentityFields(model: PatientListRespModel) {
        val identityType = model.identityType?.takeIf { it.isNotBlank() }
        val identityValue = model.identityValue?.takeIf { it.isNotBlank() }
        val hasNidOrBrn = identityType == FormDefinedParams.IDENTITY_TYPE_NID ||
            identityType == FormDefinedParams.IDENTITY_TYPE_BRN
        val isIdentityLocked = hasNidOrBrn && !identityValue.isNullOrBlank()

        identityType?.let { selectIdentityType(it) }

        if (hasNidOrBrn) {
            showIdentityValueField()
            formGenerator.updateNationalIdLabelForIdType(
                identityType,
                SecuredPreference.getIsTranslationEnabled(),
                optionsViewId = IDENTITY_TYPE_FIELD,
                viewId = IDENTITY_VALUE_FIELD,
            )
            applyIdentityValueInputType(identityType)
            identityValue?.let { setEditTextValue(IDENTITY_VALUE_FIELD, it) }
            setIdentityFieldEnabled(IDENTITY_VALUE_FIELD, !isIdentityLocked)
        }

        setIdentityFieldEnabled(IDENTITY_TYPE_FIELD, !isIdentityLocked)
    }

    private fun selectIdentityType(identityType: String) {
        val typeView = formGenerator.getViewByTag(IDENTITY_TYPE_FIELD) as? Spinner ?: return
        val adapter = typeView.adapter as? CustomSpinnerAdapter ?: return
        val index = adapter.getIndexOfItemById(identityType)
        if (index > 0) {
            typeView.setSelection(index, false)
            typeView.onItemSelectedListener?.onItemSelected(
                typeView,
                typeView.selectedView,
                typeView.selectedItemPosition,
                typeView.selectedItemId,
            )
        }
    }

    private fun onIdentityTypeSelected(selectedId: String?) {
        applyIdentityValueInputType(selectedId)
        formGenerator.updateNationalIdLabelForIdType(
            selectedId,
            SecuredPreference.getIsTranslationEnabled(),
            optionsViewId = IDENTITY_TYPE_FIELD,
            viewId = IDENTITY_VALUE_FIELD,
        )
    }

    private fun applyIdentityValueInputType(identityType: String?) {
        val nationalIdView = formGenerator.getViewByTag(IDENTITY_VALUE_FIELD) as? EditText ?: return
        if (MemberRegistration.IdType.NATIONAL_ID.value == identityType) {
            nationalIdView.inputType = InputType.TYPE_CLASS_NUMBER
            val filters = nationalIdView.filters.toMutableList()
            if (filters.none { it is InputFilter.LengthFilter }) {
                filters.add(InputFilter.LengthFilter(MemberRegistration.MAX_LENGTH_NATIONAL_ID))
            }
            nationalIdView.filters = filters.toTypedArray()
        } else {
            nationalIdView.inputType = InputType.TYPE_CLASS_TEXT
            nationalIdView.filters = nationalIdView.filters
                .filterNot { it is InputFilter.LengthFilter }
                .toTypedArray()
        }
    }

    private fun setIdentityFieldEnabled(
        fieldId: String,
        enabled: Boolean,
    ) {
        formGenerator.getViewByTag(fieldId)?.let { input ->
            input.isEnabled = enabled
            if (enabled) {
                input.setBackgroundResource(R.drawable.edittext_background)
            } else {
                formGenerator.disableView(input)
            }
        }
    }

    private fun showIdentityValueField() {
        formGenerator.getViewByTag(IDENTITY_VALUE_FIELD + AssessmentDefinedParams.rootSuffix)?.visibility = View.VISIBLE
    }

    private fun renderBmi(resultHashMap: HashMap<String, Any>) {
        val bmiView = formGenerator.getViewByTag(Screening.BMI) as? AppCompatTextView ?: return
        val weight = resultHashMap[Screening.Weight] as? Double
        val height = resultHashMap[Screening.Height] as? Double
        if (weight == null || height == null) {
            bmiView.text = getString(R.string.hyphen_symbol)
            formGenerator.removeIfContains(Screening.BMI)
            return
        }
        val bmi = CommonUtils.getBMIForNcd(height, weight)
        CommonUtils.getBMIInformation(requireContext(), bmi?.toDoubleOrNull())?.let { info ->
            bmi?.toDoubleOrNull()?.let { resultHashMap[Screening.BMI] = it }
            resultHashMap[Screening.BMI_CATEGORY] = info.first
            bmiView.text = if (bmi == null) {
                getString(R.string.hyphen_symbol)
            } else {
                SpannableStringBuilder()
                    .append(bmi)
                    .color(requireContext().getColor(info.second)) {
                        append(" (${info.first})")
                    }
            }
        }
    }

    private fun prefillDateOfBirth(birthDateUtc: String) {
        val dobFormatted = DateUtils.convertDateFormat(
            birthDateUtc,
            DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
            DateUtils.DATE_ddMMyyyy,
        )
        val dobDate = DateUtils.convertStringToDate(birthDateUtc, DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ)
        formGenerator.getViewByTag(DOB_FIELD)?.let { view ->
            formGenerator.setDobValueForAgeOrDob(DOB_FIELD, birthDateUtc, dobFormatted, view)
            dobDate?.let { formGenerator.fillDetailsOnDatePickerSet(it, false, DOB_FIELD) }
            if (dobFormatted.isNotBlank()) {
                formGenerator.disableView(view)
            }
            formGenerator.hideError(DOB_FIELD)
        }
    }

    private fun setEditTextValue(
        fieldId: String,
        value: String,
    ) {
        formGenerator.getViewByTag(fieldId)?.let { formGenerator.setValueForView(value, it) }
    }

    private fun selectSingleOption(
        optionId: String,
        fieldId: String,
    ) {
        val view = formGenerator.getViewByTag("${optionId}_$fieldId")
        if (view is TextView) {
            view.isSelected = true
            view.performClick()
        }
    }

    private fun numberToInput(value: Double?): String? = value?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }

    /**
     * Groups the flat form [resultMap] into top-level family buckets (bioData, bioMetrics,
     * patientHealthHistory, ...) using the same [FormResultComposer] the enrollment flow relies on,
     * so the update payload matches the backend EnrollmentRequestDTO. Falls back to the raw map
     * under [DefinedParams.BioData] when the form layout is unavailable.
     */
    private fun groupResultByFamily(
        resultMap: HashMap<String, Any>,
        serverData: List<FormLayout>?,
    ): HashMap<String, Any> {
        // groupValues() consumes (removes) entries from the map it receives, so work on a copy to
        // avoid clearing the FormGenerator's live values (which would make every field re-validate
        // as empty on submit).
        val mapCopy = HashMap<String, Any>(resultMap)
        // The form stores Yes/No single-selects as strings, but the backend expects Booleans (same
        // as the enrollment flow). Convert before grouping so the value lands in its family bucket
        // already typed as a Boolean.
        changeToBoolean(mapCopy, FormDefinedParams.IS_REGULAR_SMOKER)
        wrapSelectedId(mapCopy, UNION_FIELD)
        wrapSelectedId(mapCopy, VILLAGE_FIELD)
        return serverData?.let {
            FormResultComposer().groupValues(serverData = it, resultMap = mapCopy).second
        } ?: hashMapOf(DefinedParams.BioData to mapCopy)
    }

    /**
     * Union and Village are editable only for a nurse login when the patient has no household
     * and was enrolled by a nurse.
     */
    private fun canEditNurseLocation(model: PatientListRespModel): Boolean {
        if (!CommonUtils.isNurse()) return false
        if (model.houseHoldId != null) return false
        return model.createdByRoleName.equals(RoleConstant.NURSE, ignoreCase = true)
    }

    private fun applyNurseLocationFields(model: PatientListRespModel) {
        if (!canEditNurseLocation(model)) return
        if (!showLocationFields()) return
        pendingUnionId = model.villageId?.toLongOrNull()
        pendingVillageId = model.subVillageId?.toLongOrNull()
        if (!nurseLocationLoaded) {
            nurseLocationLoaded = true
            viewModel.loadUnionsForNurse()
        }
    }

    private fun showLocationFields(): Boolean {
        val unionRoot = formGenerator.getViewByTag(UNION_FIELD + AssessmentDefinedParams.rootSuffix) ?: return false
        val villageRoot = formGenerator.getViewByTag(VILLAGE_FIELD + AssessmentDefinedParams.rootSuffix) ?: return false
        unionRoot.visibility = View.VISIBLE
        villageRoot.visibility = View.VISIBLE
        return true
    }

    private fun onUnionListLoaded(resourceState: Resource<LocalSpinnerResponse>) {
        if (resourceState.state != ResourceState.SUCCESS) return
        val data = resourceState.data ?: return
        formGenerator.spinnerDataInjection(data, EntityMapper.getResultSpinnerMapList(data))
        pendingUnionId?.let { unionId ->
            formGenerator.getViewByTag(UNION_FIELD)?.let { view ->
                formGenerator.setValueForView(unionId, view)
            }
        }
    }

    private fun onVillageListLoaded(resourceState: Resource<LocalSpinnerResponse>) {
        if (resourceState.state != ResourceState.SUCCESS) return
        val data = resourceState.data ?: return
        formGenerator.spinnerDataInjection(data, EntityMapper.getResultSpinnerMapList(data))
        val villageId = pendingVillageId ?: return
        formGenerator.getViewByTag(VILLAGE_FIELD)?.let { view ->
            formGenerator.setValueForView(villageId, view)
        }
        pendingVillageId = null
    }

    /**
     * Puts the selected Union and Village into the update body as
     * bioData.village.id and bioData.subVillage.id, and drops the spinner name
     * leftover from the top-level map.
     */
    private fun wrapSelectedId(
        map: HashMap<String, Any>,
        key: String,
    ) {
        val value = map.remove(key) ?: return
        map.remove(key + FormDefinedParams.SPINNER_VALUE)
        if (value is Map<*, *>) {
            map[key] = value
            return
        }
        map[key] = mapOf(FormDefinedParams.ID to value)
    }

    /** Rewrites a Yes/No single-select answer stored as a string into the Boolean the backend expects. */
    private fun changeToBoolean(
        map: HashMap<String, Any>,
        key: String,
    ) {
        map[key]?.let { value ->
            map[key] = when (value) {
                is Boolean -> value
                is String -> value.equals(DefinedParams.YES, ignoreCase = true)
                else -> false
            }
        }
    }

    /**
     * Handled from the activity.
     */
    override fun getUserJourney(): String? = null

    companion object {
        const val TAG = "NCDPatientEditFragment"
        private const val REGISTRATION_FORM_ASSET = "registration.json"
        private const val DOB_FIELD = "dateOfBirth"
        private const val GENDER_FIELD = "gender"
        private const val IS_PREGNANT_FIELD = "isPregnant"
        private const val HEIGHT_FIELD = "height"
        private const val WEIGHT_FIELD = "weight"
        private const val IS_REGULAR_SMOKER_FIELD = "isRegularSmoker"
        private const val HEART_ATTACK_FIELD = "heartAttack"
        private const val STROKE_FIELD = "stroke"
        private const val KIDNEY_DISEASE_FIELD = "kidneyDisease"
        private const val COPD_FIELD = "copd"
        private const val HOUSE_NUMBER_FIELD = "houseNumber"
        private const val IDENTITY_TYPE_FIELD = FormDefinedParams.IDENTITY_TYPE
        private const val IDENTITY_VALUE_FIELD = FormDefinedParams.IDENTITY_VALUE
    }
}
