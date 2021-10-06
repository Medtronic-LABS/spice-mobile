package com.mdtlabs.ncd.formgeneration

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.text.InputFilter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.ActivityResultLauncher
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.forEach
import androidx.core.widget.addTextChangedListener
import com.google.android.material.chip.ChipGroup
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.dp
import com.mdtlabs.ncd.appextensions.hideKeyboard
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.appextensions.textSizeSsp
import com.mdtlabs.ncd.common.AppConstants.INTENT_SPINNER_ID
import com.mdtlabs.ncd.common.AppConstants.INTENT_SPINNER_ITEMS
import com.mdtlabs.ncd.common.AppConstants.INTENT_SPINNER_SELECTED_ITEM
import com.mdtlabs.ncd.common.ViewUtil.showDatePicker
import com.mdtlabs.ncd.databinding.*
import com.mdtlabs.ncd.formgeneration.definedproperties.BlockCertainCharacterFilter
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams.ACTION_FORM_SUBMISSION
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams.GONE
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams.INVISIBLE
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams.SSP16
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams.VISIBLE
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_AGE
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_BP
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_BUTTON
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_CARD_FAMILY
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_CHEKBOX
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_DATEPICKER
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_EDITTEXT
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_RADIOGROUP
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_SPINNER
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_TAG
import com.mdtlabs.ncd.formgeneration.definedproperties.ViewType.VIEW_TYPE_FORM_TEXTLABEL
import com.mdtlabs.ncd.formgeneration.model.FormLayout
import com.mdtlabs.ncd.ui.formsupport.SpinnerSelectionActivity
import com.robertlevonyan.views.chip.Chip
import com.robertlevonyan.views.chip.OnCloseClickListener
import timber.log.Timber
import java.text.SimpleDateFormat
import java.util.*
import kotlin.collections.ArrayList
import kotlin.collections.HashMap


class FormGenerator(
    var context: Context,
    private val parentLayout: LinearLayout,
    private val resultLauncher: ActivityResultLauncher<Intent>,
) : ContextWrapper(context) {

    private val rootSuffix = "rootView"

    private val errorSuffix = "errorMessageView"

    private val resultHashMap = HashMap<String, Any>()

    private var serverData: List<FormLayout?>? = null


    fun populateViews(serverData: List<FormLayout>) {
        this.serverData = serverData
        parentLayout.removeAllViews()
        serverData.forEach { serverViewModel ->
            when (serverViewModel.viewType) {
                VIEW_TYPE_FORM_EDITTEXT -> createEditText(serverViewModel)
                VIEW_TYPE_FORM_CARD_FAMILY -> createCardViewFamily(serverViewModel)
                VIEW_TYPE_FORM_RADIOGROUP -> createRadioGroup(serverViewModel)
                VIEW_TYPE_FORM_DATEPICKER -> createDatePicker(serverViewModel)
                VIEW_TYPE_FORM_SPINNER -> createSpinner(serverViewModel)
                VIEW_TYPE_FORM_BP -> createBPView(serverViewModel)
                VIEW_TYPE_FORM_TEXTLABEL -> createTextLabel(serverViewModel)
                VIEW_TYPE_FORM_AGE -> createAgeView(serverViewModel)
                VIEW_TYPE_FORM_CHEKBOX -> createCheckBoxView(serverViewModel)
                VIEW_TYPE_FORM_TAG -> createTagView(serverViewModel)
                VIEW_TYPE_FORM_BUTTON -> createFormSubmitButton(serverViewModel)
            }
        }
    }

    private fun createTagView(serverViewModel: FormLayout) {
        val binding = TagviewLayoutBinding.inflate(LayoutInflater.from(context))
        serverViewModel.apply {
            setViewVisibility(visibility, binding.root)
            binding.root.tag = id + rootSuffix
            binding.tvTitle.text = title
            binding.ivAdd.setOnClickListener {
                val userInput = binding.etUserInput.text
                if (userInput.isNullOrEmpty()) {
                    return@setOnClickListener
                } else {
                    if (resultHashMap.containsKey(id)) {
                        val list = resultHashMap[id] as ArrayList<String>
                        if (!list.contains(userInput.toString())) {
                            list.add(userInput.toString())
                            createChipViews(binding.tagViewGroup, id)
                        }
                    } else {
                        val list = ArrayList<String>()
                        list.add(userInput.toString())
                        resultHashMap[id] = list
                        createChipViews(binding.tagViewGroup, id)
                    }
                }
                binding.etUserInput.setText("")
                context.hideKeyboard(binding.etUserInput)
            }
            getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                parentLayout.addView(binding.root)
            }
        }
    }

    private fun createChipViews(tagViewGroup: ChipGroup, id: String) {
        tagViewGroup.removeAllViews()
        val list = resultHashMap[id] as ArrayList<*>
        list.forEach { label ->
            if (label is String) {
                val chip = Chip(context)
                chip.setText(label)
                chip.chipBackgroundColor = ContextCompat.getColor(context, R.color.cobalt_blue)
                chip.chipTextColor = ContextCompat.getColor(context, R.color.white)
                chip.closable = true
                chip.textSizeSsp = SSP16
                chip.chipCloseColor = ContextCompat.getColor(context, R.color.white)
                chip.onCloseClickListener = OnCloseClickListener {
                    if (resultHashMap.containsKey(id)) {
                        resultHashMap[id] = list.filter { it != label }
                        createChipViews(tagViewGroup, id)
                    }
                }
                tagViewGroup.addView(chip)
            }
        }
    }

    private fun createFormSubmitButton(serverViewModel: FormLayout) {
        val binding = ButtonLayoutBinding.inflate(LayoutInflater.from(context))
        serverViewModel.apply {
            setViewVisibility(visibility, binding.root)
            binding.root.tag = id + rootSuffix
            binding.actionButton.tag = id
            binding.actionButton.text = title
            binding.actionButton.setOnClickListener {
                when (action) {
                    ACTION_FORM_SUBMISSION -> {
                        validateInputs()
                    }
                }
            }
            getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                parentLayout.addView(binding.root)
            }
        }
    }

    private fun validateInputs() {
        serverData?.forEach { serverViewModel ->
            serverViewModel?.apply {
                if (isMandatory && !resultHashMap.containsKey(id) && isViewVisible(id) && isViewEnabled(
                        id
                    )
                ) {
                    showValidationMessage(serverViewModel)
                    Toast.makeText(
                        context,
                        getString(R.string.please_check_your_inputs),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    hideValidationField(serverViewModel)
                }
            }
        }
    }

    private fun isViewEnabled(id: String): Boolean {
        val view = getViewByTag(id)
        return view != null && view.isEnabled
    }

    private fun isViewVisible(id: String): Boolean {
        val view = getViewByTag(id + rootSuffix)
        return view != null && view.visibility == View.VISIBLE
    }

    private fun hideValidationField(serverViewModel: FormLayout) {
        serverViewModel.apply {
            val view = getViewByTag(serverViewModel.id + errorSuffix)
            if (view is TextView && view.visibility == View.VISIBLE) {
                view.visibility = View.GONE
            }
        }

        resultHashMap.forEach {
            Timber.d("key=>${it.key},value=>${it.value}")
        }
    }

    private fun showValidationMessage(serverViewModel: FormLayout) {
        serverViewModel.apply {
            val view = getViewByTag(serverViewModel.id + errorSuffix)
            if (view is TextView) {
                view.visibility = View.VISIBLE
                view.text = errorMessage ?: getString(R.string.default_user_input_error)
            }
        }
    }

    private fun createCheckBoxView(serverViewModel: FormLayout) {
        val binding = CheckboxLayoutBinding.inflate(LayoutInflater.from(context))
        serverViewModel.apply {
            setViewVisibility(visibility, binding.root)
            binding.root.tag = id + rootSuffix
            binding.checkBoxRoot.tag = id
            binding.tvErrorMessage.tag = id + errorSuffix
            binding.tvTitle.text = title
            optionsList?.forEachIndexed { index, map ->
                val name = map[DefinedParams.NAME]
                if (name != null && name is String) {
                    val checkBox = CheckBox(binding.root.context)
                    val layoutParamsCompat = LinearLayout.LayoutParams(
                        RadioGroup.LayoutParams.WRAP_CONTENT,
                        RadioGroup.LayoutParams.WRAP_CONTENT
                    )
                    layoutParamsCompat.setMargins(0, 30.dp, 0, 30.dp)
                    checkBox.layoutParams = layoutParamsCompat
                    checkBox.text = name
                    checkBox.setTextColor(ContextCompat.getColor(context, R.color.navy_blue))
                    checkBox.textSizeSsp = SSP16
                    checkBox.id = index
                    checkBox.setOnCheckedChangeListener { _, boolean ->
                        if (boolean) {
                            if (resultHashMap.containsKey(id)) {
                                val list = resultHashMap[id] as ArrayList<Map<String, Any>>
                                val selectedMap =
                                    list.find { it[DefinedParams.ID] == map[DefinedParams.ID] }
                                if (selectedMap == null) {
                                    list.add(map)
                                }
                            } else {
                                val list = ArrayList<Map<String, Any>>()
                                list.add(map)
                                resultHashMap[id] = list
                            }
                        } else {
                            if (resultHashMap.containsKey(id)) {
                                val list = resultHashMap[id] as ArrayList<Map<String, Any>>
                                val selectedMap =
                                    list.find { it[DefinedParams.ID] == map[DefinedParams.ID] }
                                if (selectedMap != null) {
                                    list.remove(map)
                                }
                                if (list.isEmpty()) {
                                    resultHashMap.remove(id)
                                }
                            }
                        }
                    }
                    binding.checkBoxRoot.addView(checkBox)
                }
            }
            orientation?.let {
                binding.checkBoxRoot.orientation = it
            }

            if (isMandatory)
                binding.tvTitle.markMandatory()

            getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                parentLayout.addView(binding.root)
            }
        }
    }

    private fun createAgeView(serverViewModel: FormLayout) {
        val binding = AgeLayoutBinding.inflate(LayoutInflater.from(context))
        serverViewModel.apply {
            setViewVisibility(visibility, binding.root)
            binding.root.tag = id + rootSuffix
            binding.actualHolder.tag = id
            binding.tvErrorMessage.tag = id + errorSuffix

            binding.actualHolder.setOnClickListener {
                openDatePicker(serverViewModel, binding.etDateOfBirth)
            }

            binding.etAgeInYears.addTextChangedListener { editable ->
                if (editable.isNullOrEmpty()) {
                    removeMapValue(id, DefinedParams.AgeInYears)
                    setConditionalVisibility(serverViewModel, null)
                } else {
                    addOrUpdateMapValue(id, editable.toString(), DefinedParams.AgeInYears)
                    setConditionalVisibility(serverViewModel, editable.toString())
                }
            }

            if (isMandatory) {
                binding.tvDateOfBirth.markMandatory()
                binding.tvAge.markMandatory()

            }
            getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                parentLayout.addView(binding.root)
            }
        }
    }

    private fun createTextLabel(serverViewModel: FormLayout) {
        val binding = TextLabelLayoutBinding.inflate(LayoutInflater.from(context))
        serverViewModel.apply {
            setViewVisibility(visibility, binding.root)
            binding.root.tag = id + rootSuffix
            binding.tvTitle.tag = id
            binding.tvTitle.text = title

            getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                parentLayout.addView(binding.root)
            }
        }
    }

    private fun createBPView(serverViewModel: FormLayout) {
        val binding = BpLayoutBinding.inflate(LayoutInflater.from(context))
        serverViewModel.apply {
            setViewVisibility(visibility, binding.root)
            binding.root.tag = id + rootSuffix
            binding.actualHolder.tag = id
            binding.tvErrorMessage.tag = id + errorSuffix
            binding.tvTitle.text = title

            if (isMandatory) {
                binding.tvTitle.markMandatory()
            }

            binding.etSystolic.addTextChangedListener { editable ->
                if (editable.isNullOrEmpty()) {
                    removeMapValue(id, DefinedParams.Systolic)
                } else {
                    addOrUpdateMapValue(id, editable.toString(), DefinedParams.Systolic)
                }
            }

            binding.etDiastolic.addTextChangedListener { editable ->
                if (editable.isNullOrEmpty()) {
                    removeMapValue(id, DefinedParams.Systolic)
                } else {
                    addOrUpdateMapValue(id, editable.toString(), DefinedParams.Diastolic)
                }
            }

            binding.etPulse.addTextChangedListener { editable ->
                if (editable.isNullOrEmpty()) {
                    removeMapValue(id, DefinedParams.Systolic)
                } else {
                    addOrUpdateMapValue(id, editable.toString(), DefinedParams.Pulse)
                }
            }

            getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                parentLayout.addView(binding.root)
            }

        }
    }

    private fun removeMapValue(id: String, definedParam: String) {
        if (resultHashMap.containsKey(id)) {
            val map = resultHashMap[id] as HashMap<*, *>
            if (map.containsKey(definedParam)) {
                map.remove(definedParam)
            }
        }
    }

    private fun addOrUpdateMapValue(id: String, actualValue: String, definedParam: String) {
        if (resultHashMap.containsKey(id)) {
            val map = resultHashMap[id] as HashMap<String, Any>
            map[definedParam] = actualValue
        } else {
            val map = HashMap<String, Any>()
            map[definedParam] = actualValue
            resultHashMap[id] = map
        }
    }

    private fun createSpinner(serverViewModel: FormLayout) {
        val binding = SpinnerLayoutBinding.inflate(LayoutInflater.from(context))
        serverViewModel.apply {
            setViewVisibility(visibility, binding.root)
            binding.root.tag = id + rootSuffix
            binding.etUserInput.tag = id
            binding.tvErrorMessage.tag = id + errorSuffix
            binding.tvTitle.text = title
            if (isMandatory) {
                binding.tvTitle.markMandatory()
            }
            binding.etUserInput.setOnClickListener {
                if (optionsList != null && optionsList!!.isNotEmpty()) {
                    val intent = Intent(context, SpinnerSelectionActivity::class.java)
                    intent.putExtra(INTENT_SPINNER_ITEMS, optionsList)
                    intent.putExtra(INTENT_SPINNER_ID, id)
                    resultLauncher.launch(intent)
                }
            }
            getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                parentLayout.addView(binding.root)
            }

        }
    }

    private fun createDatePicker(serverViewModel: FormLayout) {
        val binding = DatepickerLayoutBinding.inflate(LayoutInflater.from(context))
        serverViewModel.apply {
            setViewVisibility(visibility, binding.root)
            binding.root.tag = id + rootSuffix
            binding.etUserInput.tag = id
            binding.tvErrorMessage.tag = id + errorSuffix
            binding.tvTitle.text = title
            binding.etUserInput.setOnClickListener {
                openDatePicker(serverViewModel, binding.etUserInput)
            }

            if (isMandatory) {
                binding.tvTitle.markMandatory()
            }
            getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                parentLayout.addView(binding.root)
            }

            binding.etUserInput.addTextChangedListener { editable ->
                if (editable.isNullOrEmpty()) {
                    resultHashMap.remove(id)
                    setConditionalVisibility(serverViewModel, null)
                } else {
                    resultHashMap[id] = editable.toString()
                    setConditionalVisibility(serverViewModel, editable.toString())
                }
            }
        }
    }


    private fun createRadioGroup(serverViewModel: FormLayout) {
        val binding = RadioGroupLayoutBinding.inflate(LayoutInflater.from(context))
        serverViewModel.apply {
            setViewVisibility(visibility, binding.root)
            binding.root.tag = id + rootSuffix
            binding.rgGroup.tag = id
            binding.tvErrorMessage.tag = id + errorSuffix
            binding.tvTitle.text = title
            optionsList?.forEachIndexed { index, map ->
                val name = map[DefinedParams.NAME]
                if (name != null && name is String) {
                    val radioButton = RadioButton(binding.rgGroup.context)
                    radioButton.id = index
                    radioButton.setPadding(20.dp, 0, 20.dp, 0)
                    radioButton.setTextColor(ContextCompat.getColor(context, R.color.navy_blue))
                    radioButton.textSizeSsp = SSP16
                    radioButton.text = name
                    radioButton.layoutParams = RadioGroup.LayoutParams(
                        RadioGroup.LayoutParams.WRAP_CONTENT,
                        RadioGroup.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                    binding.rgGroup.addView(radioButton)
                }
            }
            orientation?.let {
                binding.rgGroup.orientation = it
            } ?: kotlin.run {
                binding.rgGroup.orientation = LinearLayout.HORIZONTAL
            }

            if (isMandatory)
                binding.tvTitle.markMandatory()

            getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                parentLayout.addView(binding.root)
            }

            binding.rgGroup.setOnCheckedChangeListener { _, checkedId ->
                optionsList?.let {
                    resultHashMap[id] = it[checkedId]
                    setConditionalVisibility(
                        serverViewModel,
                        it[checkedId][DefinedParams.NAME] as String? ?: ""
                    )
                }
            }
        }
    }

    private fun createEditText(serverViewModel: FormLayout) {
        val binding = EdittextLayoutBinding.inflate(LayoutInflater.from(context))

        serverViewModel.apply {
            setViewVisibility(visibility, binding.root)
            binding.root.tag = id + rootSuffix
            binding.etUserInput.tag = id
            binding.tvErrorMessage.tag = id + errorSuffix

            if (title.isNotEmpty()) {
                binding.tvTitle.text = title
            }

            if (isMandatory) {
                binding.tvTitle.markMandatory()
            }

            defaultValue?.let {
                binding.etUserInput.setText(it)
                resultHashMap[id] = it
            }

            isEnabled?.let {
                binding.etUserInput.isEnabled = it
            }

            val inputFilter = arrayListOf<InputFilter>()

            maxLength?.let {
                inputFilter.add(InputFilter.LengthFilter(it))
            }
            blockedCharacterSet?.let {
                inputFilter.add(BlockCertainCharacterFilter(it))
            }

            if (inputFilter.isNotEmpty()) {
                try {
                    binding.etUserInput.filters = inputFilter.toTypedArray()
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            inputType?.let { binding.etUserInput.inputType = it }

            getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                parentLayout.addView(binding.root)
            }

            binding.etUserInput.addTextChangedListener { editTable ->
                Timber.d(editTable.toString())
                if (editTable.isNullOrEmpty()) {
                    resultHashMap.remove(id)
                    setConditionalVisibility(serverViewModel, null)
                } else {
                    resultHashMap[id] = editTable.toString()
                    setConditionalVisibility(serverViewModel, editTable.toString())
                }
            }
        }

    }

    private fun setConditionalVisibility(model: FormLayout, actualValue: String?) {
        val conditionList = model.condition
        if (conditionList == null || conditionList.isEmpty())
            return

        conditionList.forEach { conditionalModel ->
            conditionalModel.apply {
                targetId ?: return@apply
                val targetedView = parentLayout.findViewWithTag<View>(targetId + rootSuffix)
                targetedView ?: return@apply
                if (visibility != null) {
                    if (!eq.isNullOrEmpty()) {
                        if (eq == actualValue) {
                            setViewVisibility(visibility, targetedView, true)
                        } else {
                            val targetModel = serverData?.find { it?.id == targetId }
                            setViewVisibility(targetModel?.visibility, targetedView, true)
                        }
                    }
                } else if (lengthGreaterThan != null) {
                    enabled ?: return@apply
                    if (actualValue != null && actualValue.length > lengthGreaterThan!!) {
                        setViewEnableDisable(enabled, targetedView)
                    } else {
                        val targetModel = serverData?.find { it?.id == targetId }
                        setViewEnableDisable(targetModel?.isEnabled, targetedView)
                    }
                } else {
                    return@apply
                }
            }
        }


    }

    private fun setViewEnableDisable(enabled: Boolean?, rootLyt: View) {

        recursiveLoopChildren(rootLyt as ViewGroup, { view ->
            view?.apply {
                if (enabled == null) {
                    this.isEnabled = true
                    return@apply
                }
                this.isEnabled = enabled
            }
        }) { viewGroup ->

            viewGroup?.forEach { view ->
                view.apply {
                    if (enabled == null) {
                        this.isEnabled = true
                        return@apply
                    }
                    this.isEnabled = enabled
                }
            }
        }
    }

    private fun setViewVisibility(visibility: String?, root: View, resetValue: Boolean = false) {

        if (resetValue && visibility != null && visibility != VISIBLE) {
            resetChildViews(root)
        }

        when (visibility) {
            VISIBLE -> {
                root.visibility = View.VISIBLE
            }
            INVISIBLE -> {
                root.visibility = View.INVISIBLE
            }
            GONE -> {
                root.visibility = View.GONE
            }
            else -> {
                root.visibility = View.VISIBLE
            }
        }
    }

    private fun createCardViewFamily(serverViewModel: FormLayout) {
        val binding = CardLayoutBinding.inflate(LayoutInflater.from(context))
        serverViewModel.apply {
            setViewVisibility(visibility, binding.root)
            binding.root.tag = id + rootSuffix
            binding.llFamilyRoot.tag = id
            binding.cardTitle.text = title
            getFamilyView(family)?.addView(binding.root) ?: kotlin.run {
                parentLayout.addView(binding.root)
            }

            binding.ivExpand.setOnClickListener {
                if (binding.llFamilyRoot.visibility == View.GONE) {
                    binding.ivExpand.setImageDrawable(
                        ContextCompat.getDrawable(
                            context,
                            R.drawable.ic_minimize
                        )
                    )
                    binding.llFamilyRoot.visibility = View.VISIBLE
                    val face = ResourcesCompat.getFont(context, R.font.dmsans_medium)
                    binding.cardTitle.typeface = face
                    binding.cardTitle.setTextColor(
                        ContextCompat.getColor(
                            context,
                            R.color.cobalt_blue
                        )
                    )
                } else {
                    binding.llFamilyRoot.visibility = View.GONE
                    val face = ResourcesCompat.getFont(context, R.font.dmsans_regular)
                    binding.cardTitle.typeface = face
                    binding.ivExpand.setImageDrawable(
                        ContextCompat.getDrawable(
                            context,
                            R.drawable.ic_expand
                        )
                    )
                    binding.cardTitle.setTextColor(
                        ContextCompat.getColor(
                            context,
                            R.color.navy_blue
                        )
                    )
                }
            }
        }

    }

    private fun getFamilyView(family: String?): LinearLayout? {
        family ?: return null
        return parentLayout.findViewWithTag(family)
    }

    private fun openDatePicker(serverViewModel: FormLayout, userInput: AppCompatTextView) {
        serverViewModel.apply {
            showDatePicker(
                context = context,
                disableFutureDate = disableFutureDate ?: false,
                minDate = minDate,
                maxDate = maxDate
            ) { _, year, month, dayOfMonth ->
                val stringDate = "$dayOfMonth-$month-$year"
                val defaultFormat = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
                val date = defaultFormat.parse(stringDate)
                date?.let {
                    userInput.text = defaultFormat.format(it)
                    if (viewType == VIEW_TYPE_FORM_AGE) {
                        addOrUpdateMapValue(id, defaultFormat.format(it), DefinedParams.DateOfBirth)
                    }
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    fun onSpinnerActivityResult(resultIntent: Intent) {
        if (resultIntent.hasExtra(INTENT_SPINNER_SELECTED_ITEM) && resultIntent.hasExtra(
                INTENT_SPINNER_ID
            )
        ) {
            val spinnerId = resultIntent.getStringExtra(INTENT_SPINNER_ID)
            spinnerId?.let {
                try {
                    val selectedItem =
                        resultIntent.getSerializableExtra(INTENT_SPINNER_SELECTED_ITEM) as ArrayList<Map<String, Any>>
                    val spinnerTextView = parentLayout.findViewWithTag<AppCompatTextView>(spinnerId)
                    if (selectedItem.isNotEmpty()) {
                        resultHashMap[spinnerId] = selectedItem[0]
                        spinnerTextView.text = selectedItem[0][DefinedParams.NAME] as String? ?: ""
                        val serverViewModel = serverData?.find { it?.id == spinnerId }
                        serverViewModel?.let {
                            setConditionalVisibility(
                                serverViewModel,
                                selectedItem[0][DefinedParams.NAME] as String?
                            )
                        } ?: return
                    } else {
                        val serverViewModel = serverData?.find { it?.id == spinnerId }
                        serverViewModel?.let {
                            setConditionalVisibility(serverViewModel, null)
                        } ?: return
                    }
                } catch (e: Exception) {
                    return
                }
            }
        }
    }

    private fun recursiveLoopChildren(
        parent: ViewGroup,
        viewItem: (view: View?) -> Unit,
        viewGroupItem: (viewGroup: ViewGroup?) -> Unit
    ) {
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            if (child is ViewGroup) {
                recursiveLoopChildren(child, {
                    viewItem.invoke(it)
                }) { viewGroup ->
                    viewGroupItem.invoke(viewGroup)
                }
                if (child.tag != null) {
                    viewGroupItem.invoke(child)
                }

            } else {
                if (child != null && child.tag != null) {
                    // DO SOMETHING WITH VIEW
                    viewItem.invoke(child)
                }
            }
        }
    }


    private fun resetChildViews(rootLyt: View) {
        recursiveLoopChildren(rootLyt as ViewGroup, { view ->
            view?.apply {
                val model = serverData?.find { it?.id == tag }
                when (model?.viewType) {
                    VIEW_TYPE_FORM_DATEPICKER,
                    VIEW_TYPE_FORM_SPINNER,
                    VIEW_TYPE_FORM_EDITTEXT -> resetEditTextDatePicker(this, model)
                }
            }
        }) { viewGroup ->
            viewGroup?.apply {
                val model = serverData?.find { it?.id == tag }
                when (model?.viewType) {
                    VIEW_TYPE_FORM_RADIOGROUP -> resetRadioGroup(this, model)
                    //  VIEW_TYPE_FORM_CHECKBOX -> resetCheckbox(this, model)
                }
            }
        }
    }

    private fun resetEditTextDatePicker(view: View, model: FormLayout) {
        if (view is EditText) {
            model.defaultValue?.let {
                view.setText(it)
            } ?: kotlin.run {
                view.text.clear()
            }
        } else if (view is TextView) {
            model.defaultValue?.let {
                view.text = it
            } ?: kotlin.run {
                view.text = ""
            }
        }
    }

    private fun resetRadioGroup(rgGroup: View, model: FormLayout) {
        if (rgGroup is RadioGroup) {
            model.defaultValue?.let { selectedOption ->
                val count = rgGroup.childCount
                count.let {
                    for (i in 0..count) {
                        rgGroup.forEach {
                            if (it is RadioButton) {
                                if (it.text == selectedOption) {
                                    it.isChecked = true
                                }
                            }
                        }
                    }
                }
            } ?: kotlin.run {
                rgGroup.forEach {
                    if (it is RadioButton) {
                        it.isChecked = false
                    }
                }
            }
        }
    }

    private fun getViewByTag(tag: String): View? {
        return parentLayout.findViewWithTag(tag)
    }

}