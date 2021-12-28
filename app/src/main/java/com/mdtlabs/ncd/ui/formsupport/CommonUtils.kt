package com.mdtlabs.ncd.ui.formsupport

import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.data.ui.BpModel
import com.mdtlabs.ncd.formgeneration.FormGenerator
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import java.util.*
import kotlin.collections.HashMap
import kotlin.math.roundToInt

object CommonUtils {

    fun checkAssessmentCondition(
        systolicAverage: Int? = null,
        diastolicAverage: Int? = null,
        phQ4Score: Int? = null,
        fbs: Double,
        rbs: Double
    ): Boolean {
        var status = false
        if (systolicAverage ?: 0 > DefinedParams.UpperLimitSystolic || diastolicAverage ?: 0 > DefinedParams.UpperLimitDiastolic) {
            status = true
        } else if (phQ4Score ?: 0 > 4) {
            status = true
        } else if (fbs > 6.1 || rbs >= 7.8) {
            status = true
        }
        return status
    }


    fun calculatePHQ4Score(map: HashMap<String, Any>): Int {
        val optionsMap = HashMap<String,String>()
        var phq4Score = 0
        if (map.containsKey(DefinedParams.MentalHealthViewId)) {
            val mentalHealthResultMap = map[DefinedParams.MentalHealthViewId]
            if (mentalHealthResultMap is Map<*, *>) {
                mentalHealthResultMap.keys.forEach { key ->
                    val actualValue = mentalHealthResultMap[key]
                    if (actualValue is HashMap<*,*>) {
                        when (actualValue[DefinedParams.NAME] as String) {
                            DefinedParams.NotAtAll -> phq4Score += DefinedParams.ScoreNotAtAll
                            DefinedParams.SeveralDays -> phq4Score += DefinedParams.ScoreSeveralDays
                            DefinedParams.MoreThanHalfADay -> phq4Score += DefinedParams.ScoreMoreThanHalfADay
                            DefinedParams.NearlyEveryDay -> phq4Score += DefinedParams.ScoreNearlyEveryDay
                        }

                        if(actualValue.containsKey(DefinedParams.Question_Id) && actualValue.containsKey(DefinedParams.Answer_Id))
                            optionsMap[actualValue[DefinedParams.Question_Id] as String] = actualValue[DefinedParams.Answer_Id] as String
                    }
                }
            }
            map[DefinedParams.PHQ4_Score] = phq4Score
            map[DefinedParams.PHQ4_Result] = optionsMap
            return phq4Score
        }
        return phq4Score
    }

    fun calculateBMIValues(map: HashMap<String, Any>) {
        val bmiValue: Double?
        if (map.containsKey(DefinedParams.Weight) &&
            map.containsKey(DefinedParams.Height)
        ) {
            val weight: Double
            val height: Double

            if (map[DefinedParams.Height] is String && map[DefinedParams.Weight] is String) {
                weight = (map[DefinedParams.Weight] as String).toDouble()
                height = (map[DefinedParams.Height] as String).toDouble()
            } else {
                weight = map[DefinedParams.Weight] as Double
                height = map[DefinedParams.Height] as Double
            }

            bmiValue = (((weight / height) / height) * 10000)
            map[DefinedParams.BMI] = bmiValue.roundToInt()
        }
    }


    fun processLastMealTime(map: HashMap<String, Any>) {
        if (map.containsKey(DefinedParams.lastMealTime)) {
            val lastMealTimeMap = map[DefinedParams.lastMealTime] as Map<*, *>
            if (lastMealTimeMap.containsKey(DefinedParams.Hour) &&
                lastMealTimeMap.containsKey(DefinedParams.Minute) &&
                lastMealTimeMap.containsKey(DefinedParams.AM_PM)
            ) {
                val hour = lastMealTimeMap[DefinedParams.Hour] as String
                val minute = lastMealTimeMap[DefinedParams.Minute] as String
                val amPm = lastMealTimeMap[DefinedParams.AM_PM] as String
                val calendar = Calendar.getInstance()

                if(lastMealTimeMap.containsKey(DefinedParams.Last_Meal_Date)){
                    val lastMealDate = lastMealTimeMap[DefinedParams.Last_Meal_Date] as String
                    if(lastMealDate.equals(DefinedParams.Yesterday, ignoreCase = true))
                    {
                        calendar.add(Calendar.DAY_OF_MONTH, -1)
                    }
                }

                if (amPm == DefinedParams.AM) {
                    calendar.set(Calendar.HOUR_OF_DAY, hour.toDouble().roundToInt())
                } else {
                    calendar.set(Calendar.HOUR_OF_DAY, hour.toDouble().roundToInt() + 12)
                }
                calendar.set(Calendar.MINUTE, minute.toDouble().roundToInt())
                calendar.set(Calendar.SECOND, calendar.getActualMinimum(Calendar.SECOND))
                map.remove(DefinedParams.lastMealTime)
                map[DefinedParams.lastMealTime] = calendar.timeInMillis
            }
        }
    }


    fun calculateBloodGlucose(map: HashMap<String, Any>, formGenerator: FormGenerator) {
        if (map.containsKey(DefinedParams.BloodGlucoseID)) {
            val bloodGlucoseString = map[DefinedParams.BloodGlucoseID]
            var bloodGlucoseValue: Double? = null
            if (bloodGlucoseString is String) {
                bloodGlucoseValue = bloodGlucoseString.toDoubleOrNull()
            }
            if (bloodGlucoseValue != null) {
                bloodGlucoseValue /= 18
                bloodGlucoseValue = String.format("%.1f", bloodGlucoseValue).toDouble()
                map[DefinedParams.Glucose_Value] = bloodGlucoseValue.toString()
                if (checkFBS(map)) {
                    map[DefinedParams.Glucose_Type] = "fbs"
                    formGenerator.setFbsBloodGlucose(bloodGlucoseValue)
                } else {
                    map[DefinedParams.Glucose_Type] = "rbs"
                    formGenerator.setRbsBloodGlucose(bloodGlucoseValue)
                }
                map[DefinedParams.lastMealTime] =
                    DateUtils.getDateString(map[DefinedParams.lastMealTime] as Long)
            }
        }
    }

    private fun checkFBS(map: HashMap<String, Any>): Boolean {
        if (map.containsKey(DefinedParams.lastMealTime)) {
            val lastMealCalendar = Calendar.getInstance()
            lastMealCalendar.timeInMillis = map[DefinedParams.lastMealTime] as Long
            val calendar = Calendar.getInstance()
            var different: Long = calendar.timeInMillis - lastMealCalendar.timeInMillis
            val secondsInMilli: Long = 1000
            val minutesInMilli = secondsInMilli * 60
            val hoursInMilli = minutesInMilli * 60
            val elapsedHours: Long = different / hoursInMilli
            different %= hoursInMilli
            if (elapsedHours >= 8) {
                return true
            }
        }
        return false
    }
    /*
    * With reference to FormSummaryReporter.createBpSummaryView
    * Added for Screening API - Average Blood pressure
    */
    fun calculateAverageBloodPressure(resultMap: HashMap<String, Any>) {
        if (resultMap.containsKey(DefinedParams.BP)) {
            val actualMapList = resultMap[DefinedParams.BP]
            if (actualMapList is ArrayList<*>) {
                var systolic = 0.0
                var diastolic = 0.0
                actualMapList.forEach { map ->
                    if (map is Map<*, *> && map.containsKey(DefinedParams.Systolic))
                        systolic += (map[DefinedParams.Systolic] as Double)
                    else if (map is BpModel && map.systolic != null) {
                        map.systolic?.let { systolic += it }
                    }

                    if (map is Map<*, *> && map.containsKey(DefinedParams.Diastolic))
                        diastolic += (map[DefinedParams.Diastolic] as Double)
                    else if (map is BpModel && map.diastolic != null) {
                        map.diastolic?.let { diastolic += it }
                    }
                }
//                TODO: Uncomment the below code once Average blood pressure issue is resolved in API
//                resultMap[DefinedParams.Avg_Blood_pressure] = getString(
//                    R.string.average_bp,
//                    (systolic / actualMapList.size).roundToInt(),
//                    (diastolic / actualMapList.size).roundToInt()
//                )
            }
        }
    }


}