package com.mdtlabs.ncd.ui.medicalreview.dialog

import android.os.Bundle
import android.view.*
import android.widget.TextView
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.databinding.DialogBloodGlucoseBinding
import com.mdtlabs.ncd.databinding.GlucoseLayoutBinding
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.formgeneration.formsupport.CommonUtils.calculateBloodGlucose
import com.mdtlabs.ncd.formgeneration.formsupport.CommonUtils.processLastMealTime
import com.mdtlabs.ncd.ui.customviews.DividerNCDItemDecoration
import com.mdtlabs.ncd.ui.medicalreview.model.BloodGlucose
import java.lang.reflect.Type

class BloodGlucoseDialog: DialogFragment(), View.OnClickListener {

    private lateinit var binding: DialogBloodGlucoseBinding
    private lateinit var glucoseBinding: GlucoseLayoutBinding
    private var isAddNewReading = false
    private var lastMealTime: String? = null
    private var lastMealMeridiem: String? = null
    private lateinit var readingsList: ArrayList<BloodGlucose>

    companion object {
        const val TAG = "BloodGlucoseDialog"
        fun newInstance(): BloodGlucoseDialog {
            return BloodGlucoseDialog()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialogBloodGlucoseBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initializeView()
    }

    private fun initializeView() {
        binding.ivClose.setOnClickListener(this)
        binding.addNewLayout.btnDone.setOnClickListener(this)
        binding.addNewLayout.btnAddNew.setOnClickListener(this)
        readingsList = arrayListOf<BloodGlucose>()
        setAdapter()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.ivClose -> {
                dismiss()
            }
            R.id.btnDone -> {
                if (isAddNewReading) {
                    validateGlucoseView()
                } else {
                    dismiss()
                }
            }
            R.id.btnAddNew -> {
                hideShowGlucoseView(false)
            }
        }
    }

    private fun setAdapter() {
        binding.rvBloodGlucose.layoutManager = LinearLayoutManager(binding.root.context)
        binding.rvBloodGlucose.addItemDecoration(
            DividerNCDItemDecoration(activity, R.drawable.divider)
        )
        binding.rvBloodGlucose.adapter = BloodGlucoseAdapter(readingsList)
    }

    private fun hideShowGlucoseView(isHideGlucoseView: Boolean) {
        if (isHideGlucoseView) {
            isAddNewReading = false
            lastMealTime = null
            lastMealMeridiem = null
            binding.headerDetails.visibility = View.VISIBLE
            binding.llBloodGlucoseFamilyRoot.visibility = View.GONE
            binding.addNewLayout.btnAddNew.visibility = View.VISIBLE
            binding.llBloodGlucoseFamilyRoot.removeAllViews()
        } else {
            isAddNewReading = true
            binding.headerDetails.visibility = View.GONE
            binding.llBloodGlucoseFamilyRoot.visibility = View.VISIBLE
            binding.addNewLayout.btnAddNew.visibility = View.GONE
            initializeGlucoseView()
        }
    }

    private fun initializeGlucoseView() {
        glucoseBinding = GlucoseLayoutBinding.inflate(LayoutInflater.from(context))
        binding.llBloodGlucoseFamilyRoot.addView(glucoseBinding.root)
        glucoseBinding.assessmentTimeLayout.tvTitle.text = getString(R.string.time_last_meal)
        glucoseBinding.bloodGlucoseLayout.etUserInput.hint = getString(R.string.enter_bool_glucose_reading)
        glucoseBinding.bloodGlucoseLayout.tvTitle.text = getString(R.string.blood_glucose_with_unit)
        glucoseBinding.hba1cLayout.etUserInput.hint = getString(R.string.enter_hbA1c_reading)
        glucoseBinding.hba1cLayout.tvTitle.text = getString(R.string.hba1c)
        enableDisableTimeView(false)
        handleBloodGlucoseView()
    }

    private fun handleBloodGlucoseView() {
        glucoseBinding.bloodGlucoseLayout.etUserInput.addTextChangedListener {
            if (it.isNullOrEmpty()) {
                enableDisableTimeView(false)
            } else {
                enableDisableTimeView(true)
            }
        }
    }

    private fun enableDisableTimeView(status: Boolean) {
        glucoseBinding.assessmentTimeLayout.etHour.isEnabled = status
        glucoseBinding.assessmentTimeLayout.etMinute.isEnabled = status
        glucoseBinding.assessmentTimeLayout.rbToday.isEnabled = status
        glucoseBinding.assessmentTimeLayout.rbYesterday.isEnabled = status
        glucoseBinding.assessmentTimeLayout.amBtn.isEnabled = status
        glucoseBinding.assessmentTimeLayout.pmBtn.isEnabled = status
        lastMealTime = null
        lastMealMeridiem = null
        addRadioGroupListeners()
    }

    private fun addRadioGroupListeners() {
        glucoseBinding.assessmentTimeLayout.rbToday.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                lastMealTime = DefinedParams.Today
            }
        }
        glucoseBinding.assessmentTimeLayout.rbYesterday.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                lastMealTime = DefinedParams.Yesterday
            }
        }
        glucoseBinding.assessmentTimeLayout.amBtn.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                lastMealMeridiem = DefinedParams.AM
            }
        }
        glucoseBinding.assessmentTimeLayout.pmBtn.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                lastMealMeridiem = DefinedParams.PM
            }
        }
    }

    private fun validateGlucoseView() {
        val bloodGlucose = glucoseBinding.bloodGlucoseLayout.etUserInput.text
        val hba1cValue = glucoseBinding.hba1cLayout.etUserInput.text
        if (bloodGlucose.isNullOrEmpty() && hba1cValue.isNullOrEmpty()) {
            showErrorMessage(
                getString(R.string.default_user_input_error),
                glucoseBinding.hba1cLayout.tvErrorMessage
            )
        } else {
            var resultMap = HashMap<String,Any>()
            hideErrorMessage(glucoseBinding.hba1cLayout.tvErrorMessage)
            if (!bloodGlucose.isNullOrEmpty()) {
                hideErrorMessage(glucoseBinding.bloodGlucoseLayout.tvErrorMessage)
                resultMap[DefinedParams.BloodGlucoseID] = bloodGlucose.toString()
                if (!lastMealTime.isNullOrEmpty()) {
                    var lastMealTimeMap = HashMap<String,Any>()
                    lastMealTimeMap[DefinedParams.Last_Meal_Date] = lastMealTime!!
                    val hour = glucoseBinding.assessmentTimeLayout.etHour.text
                    val minute = glucoseBinding.assessmentTimeLayout.etMinute.text
                    if (hour.isNullOrEmpty() || minute.isNullOrEmpty()) {
                        showErrorMessage(
                            getString(R.string.default_user_input_error),
                            glucoseBinding.assessmentTimeLayout.tvErrorMessage
                        )
                    } else {
                        if (!lastMealMeridiem.isNullOrEmpty()) {
                            if (((hour.toString()).toInt() > DefinedParams.MaxHourLimit) ||
                                ((minute.toString()).toInt() > DefinedParams.MaxMinutesLimit)
                            ) {
                                showErrorMessage(
                                    getString(R.string.default_user_input_error),
                                    glucoseBinding.assessmentTimeLayout.tvErrorMessage
                                )
                            } else {
                                hideErrorMessage(glucoseBinding.assessmentTimeLayout.tvErrorMessage)
                                lastMealTimeMap[DefinedParams.Hour] = hour.toString()
                                lastMealTimeMap[DefinedParams.Minute] = minute.toString()
                                lastMealTimeMap[DefinedParams.AM_PM] = lastMealMeridiem!!
                                resultMap[DefinedParams.lastMealTime] = lastMealTimeMap
                                if (!hba1cValue.isNullOrEmpty()) {
                                    resultMap[DefinedParams.Hemoglobin] = hba1cValue.toString()
                                }
                                calculateValue(resultMap)
                            }
                        } else {
                            showErrorMessage(
                                getString(R.string.default_user_input_error),
                                glucoseBinding.assessmentTimeLayout.tvErrorMessage
                            )
                        }
                    }
                } else {
                    showErrorMessage(
                        getString(R.string.default_user_input_error),
                        glucoseBinding.assessmentTimeLayout.tvErrorMessage
                    )
                }
            } else {
                hideErrorMessage(glucoseBinding.bloodGlucoseLayout.tvErrorMessage)
                resultMap[DefinedParams.Hemoglobin] = hba1cValue.toString()
                calculateValue(resultMap)
            }
        }
    }

    private fun calculateValue(resultHashMap: HashMap<String, Any>) {
        val map = HashMap<String, Any>()
        map.putAll(resultHashMap)
        processLastMealTime(map)
        calculateBloodGlucose(map)
        try {
            val gson = Gson()
            val json = gson.toJson(map)
            val type: Type = object : TypeToken<BloodGlucose>() {}.type
            val newData = gson.fromJson<BloodGlucose>(json, type)
            readingsList.add(newData)
            binding.rvBloodGlucose.adapter?.notifyDataSetChanged()
            hideShowGlucoseView(true)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun hideErrorMessage(view: TextView) {
        view.visibility = View.GONE
    }

    private fun showErrorMessage(message: String, view: TextView) {
        view.visibility = View.VISIBLE
        view.text = message
    }

}