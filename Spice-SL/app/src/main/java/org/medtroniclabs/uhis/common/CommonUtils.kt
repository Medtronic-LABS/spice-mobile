package org.medtroniclabs.uhis.common

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.AssetManager
import android.graphics.Color
import android.os.Build
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ClickableSpan
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.google.gson.Gson
import com.google.gson.internal.LinkedTreeMap
import okhttp3.ResponseBody
import org.json.JSONObject
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.appextensions.nullIfEmpty
import org.medtroniclabs.uhis.common.DateUtils.calculateAge
import org.medtroniclabs.uhis.common.RoleConstant.CHCP
import org.medtroniclabs.uhis.common.RoleConstant.CHWs
import org.medtroniclabs.uhis.common.RoleConstant.COMMUNITY_HEALTH_CARE_PROVIDER
import org.medtroniclabs.uhis.common.RoleConstant.FO
import org.medtroniclabs.uhis.common.RoleConstant.HE
import org.medtroniclabs.uhis.common.RoleConstant.HEALTH_EDUCATOR
import org.medtroniclabs.uhis.common.RoleConstant.NON_TECHNICAL_TELECOUNSELOR
import org.medtroniclabs.uhis.common.RoleConstant.PO
import org.medtroniclabs.uhis.common.RoleConstant.SHASTIYA_KORMI
import org.medtroniclabs.uhis.common.RoleConstant.TECHNICAL_TELECOUNSELOR
import org.medtroniclabs.uhis.data.ErrorResponse
import org.medtroniclabs.uhis.data.FeatureFlag
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams.GONE
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams.VISIBLE
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams.WEEK
import org.medtroniclabs.uhis.formgeneration.config.DefinedParams.WEEKS
import org.medtroniclabs.uhis.formgeneration.extension.capitalizeFirstChar
import org.medtroniclabs.uhis.formgeneration.model.BPModel
import org.medtroniclabs.uhis.formgeneration.model.FormLayout
import org.medtroniclabs.uhis.mappingkey.HouseHoldRegistration
import org.medtroniclabs.uhis.mappingkey.Screening
import org.medtroniclabs.uhis.mappingkey.Screening.CategoryDisplayName
import org.medtroniclabs.uhis.mappingkey.Screening.CategoryDisplayType
import org.medtroniclabs.uhis.mappingkey.Screening.CategoryType
import org.medtroniclabs.uhis.mappingkey.Screening.PHQ4
import org.medtroniclabs.uhis.mappingkey.Screening.SiteName
import org.medtroniclabs.uhis.mappingkey.Screening.Type
import org.medtroniclabs.uhis.mappingkey.Screening.lastMealTime
import org.medtroniclabs.uhis.mappingkey.Screening.mentalHealthScore
import org.medtroniclabs.uhis.mappingkey.Screening.mmoll
import org.medtroniclabs.uhis.mappingkey.Screening.otherType
import org.medtroniclabs.uhis.mappingkey.Screening.siteId
import org.medtroniclabs.uhis.mappingkey.Screening.userSiteId
import org.medtroniclabs.uhis.ui.MenuConstants
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

object CommonUtils {
    fun checkIsTablet(context: Context): Boolean {
        val res = context.resources?.getBoolean(R.bool.isTablet)
        return res ?: false
    }

    fun getStringFromAssets(
        fileName: String,
        assets: AssetManager,
    ): String = assets.open(fileName).bufferedReader().use { it.readText() }

    fun getIntegerOrNull(answer: Any?): Int? =
        when (answer) {
            is Int -> {
                answer
            }

            is String -> {
                answer.toIntOrNull()
            }

            else -> {
                null
            }
        }

    /**
     * Returns integer value from the answer, if the value is not integer, then returns [defaultValue]
     */
    fun getInteger(
        answer: Any?,
        defaultValue: Int = 0,
    ): Int = getIntegerOrNull(answer) ?: defaultValue

    fun getLongOrNull(answer: Any?): Long? =
        when (answer) {
            is Long -> {
                answer
            }

            is String -> {
                answer.toLongOrNull()
            }

            is Double -> {
                answer.toLong()
            }

            else -> {
                null
            }
        }

    fun getBooleanFromString(answer: Any): Boolean = (answer is String) && answer.equals(HouseHoldRegistration.YES, true)

    fun getDoubleOrNull(answer: Any?) =
        when (answer) {
            is Double -> {
                answer
            }

            is String -> {
                answer.toDoubleOrNull()
            }

            is Int -> {
                answer.toDouble()
            }

            is Long -> {
                answer.toDouble()
            }

            else -> {
                null
            }
        }

    /**
     * Returns double value from the answer else [defaultValue]
     */
    fun getDouble(
        answer: Any?,
        defaultValue: Double = 0.0,
    ): Double = getDoubleOrNull(answer) ?: defaultValue

    fun getStringOrEmptyString(answer: Any?): String = answer as? String ?: ""

    fun getStringElse(
        answer: Any?,
        alternateText: String,
    ) = if (answer is String && answer.isNotBlank()) {
        answer
    } else {
        alternateText
    }

    fun getIsBooleanFromString(answer: Any?): Boolean = (answer is String) && answer.equals(HouseHoldRegistration.YES, true)

    fun displayAge(
        dobString: String,
        context: Context,
    ): String {
        if (dobString.isBlank()) return ""
        val yearMonthWeek = DateUtils.getV2YearMonthAndWeek(dobString)
        val years = yearMonthWeek.years
        var months = yearMonthWeek.months
        val weeks = yearMonthWeek.weeks
        val days = yearMonthWeek.days

        val strBuilder = StringBuilder()

        if (months == 0 && years == 0 && weeks == 0) {
            if (days > 1) {
                strBuilder.append("$days ${context.getString(R.string.days)}")
                strBuilder.append(" ")
            } else {
                strBuilder.append("$days ${context.getString(R.string.day)}")
                strBuilder.append(" ")
            }
            return strBuilder.toString()
        }

        if (years < 5) {
            months += (years * 12)
        } else {
            strBuilder.append("$years ${context.getString(R.string.years)} ")
            strBuilder.append(" ")
        }

        if (months > 0) {
            if (months == 1) {
                strBuilder.append("$months ${context.getString(R.string.month)}")
                strBuilder.append(" ")
            } else {
                strBuilder.append("$months ${context.getString(R.string.months)}")
                strBuilder.append(" ")
            }
        }

        if (weeks > 0) {
            if (weeks == 1) {
                strBuilder.append("$weeks $WEEK")
                strBuilder.append(" ")
            } else {
                strBuilder.append("$weeks $WEEKS")
                strBuilder.append(" ")
            }
        }

        return strBuilder.toString()
    }

    fun convertListToString(dispensedList: ArrayList<String>): String =
        dispensedList
            .nullIfEmpty()
            ?.joinToString(separator = ", ") { it.capitalizeFirstChar() } ?: "-"

    fun isChw(): Boolean = SecuredPreference.getUserDetails()?.roles?.any { it.name in CHWs } == true

    fun offlineUsers(): Boolean = isChw() || isCHCP() || isFoOrPo()

    fun isSk() = SecuredPreference.getUserDetails()?.roles?.any { it.name == SHASTIYA_KORMI } == true

    fun getAgeFromDOB(
        dateOfBirth: String?,
        context: Context,
    ): String {
        if (!dateOfBirth.isNullOrBlank()) {
            val yearMonthWeek = DateUtils.getV2YearMonthAndWeek(dateOfBirth)

            if (yearMonthWeek.years >= 1) {
                return "${yearMonthWeek.years}"
            }

            val months = (yearMonthWeek.years * 12) + yearMonthWeek.months
            if (months > 0) {
                return if (months == 1) {
                    "$months ${context.getString(R.string.month)}"
                } else {
                    "$months ${
                        context.getString(
                            R.string.months,
                        )
                    }"
                }
            }

            if (yearMonthWeek.weeks > 0) {
                return if (yearMonthWeek.weeks == 1) {
                    "${yearMonthWeek.weeks} ${context.getString(R.string.week)}"
                } else {
                    "${yearMonthWeek.weeks} ${
                        context.getString(
                            R.string.weeks,
                        )
                    }"
                }
            }

            if (yearMonthWeek.days >= 0) {
                return if (yearMonthWeek.days < 2) {
                    "${yearMonthWeek.days} ${context.getString(R.string.day)}"
                } else {
                    "${yearMonthWeek.days} ${
                        context.getString(
                            R.string.days,
                        )
                    }"
                }
            }
        }
        return ""
    }

    fun getAgeFromDob(
        dateOfBirth: String?,
        month: String,
    ): String {
        if (dateOfBirth != null) {
            val age = calculateAge(dateOfBirth)
            return if (age != null && age > 5) {
                "$age"
            } else {
                val startDate = DateUtils.formatStringToDate(
                    dateOfBirth,
                    SimpleDateFormat(
                        DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                        Locale.ENGLISH,
                    ),
                )
                startDate?.let { date ->
                    "${DateUtils.calculateAgeInMonths(date)} $month"
                } ?: kotlin.run {
                    return ""
                }
            }
        } else {
            return ""
        }
    }

    private fun calculateAge(dateOfBirth: String): Int? {
        val ageTriplet = DateUtils.getYearMonthAndDate(
            dateOfBirth,
            SimpleDateFormat(
                DateUtils.DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
                Locale.ENGLISH,
            ),
        )
        val year = ageTriplet.first
        return year?.let { calculateAge(it) }
    }

    fun getGenderText(
        gender: String?,
        context: Context,
    ): String =
        if (gender.equals(DefinedParams.GENDER_MALE, true)) {
            context.getString(R.string.male_prefix)
        } else if (gender.equals(DefinedParams.GENDER_FEMALE, true)) {
            context.getString(R.string.female_prefix)
        } else {
            context.getString(R.string.gender_other_prefix)
        }

    fun translatedGender(
        context: Context,
        gender: String?,
    ): String =
        if (gender.equals(DefinedParams.GENDER_MALE, true)) {
            context.getString(R.string.male)
        } else if (gender.equals(DefinedParams.GENDER_FEMALE, true)) {
            context.getString(R.string.female)
        } else {
            context.getString(R.string.gender_other)
        }

    fun getBooleanAsString(value: Boolean): String = if (value) HouseHoldRegistration.YES else HouseHoldRegistration.NO

    fun isAlphabetsWithSpace(input: String): Boolean = input.matches(Regex(RegexConstants.Contains_Alphabets_Space))

    fun convertStringToIntString(value: String): String {
        return try {
            return value.toDouble().toInt().toString()
        } catch (_: NumberFormatException) {
            value
        }
    }

    fun getDecimalFormatted(
        value: Any?,
        pattern: String = "###.##",
    ): String {
        var formattedValue = ""
        try {
            value?.let {
                val actualValue = if (it is String) it.toDoubleOrNull() ?: "" else it
                val df = DecimalFormat(pattern, DecimalFormatSymbols(Locale.ENGLISH))
                df.roundingMode = RoundingMode.FLOOR
                if (actualValue is String) {
                    if (actualValue.isNotBlank()) {
                        formattedValue = df.format(actualValue)
                    }
                } else {
                    formattedValue = df.format(actualValue)
                }
            }
        } catch (_: Exception) {
            // Exception - Catch block
        }
        return formattedValue
    }

    fun Double?.toIntOrEmptyString(): String = this?.toInt().toString()

    fun Double?.toDoubleOrEmptyString(): String =
        if (this != null) {
            if (this == this.toInt().toDouble()) {
                this.toInt().toString()
            } else {
                this.toString()
            }
        } else {
            ""
        }

    fun getContactNumber(phNumber: String?): String? =
        SecuredPreference.getPhoneNumberCode()?.let { code ->
            val formattedCode = if (!code.startsWith("+")) "+$code" else code
            "$formattedCode $phNumber"
        }

    fun getMaxDateLimit(
        menstrualPeriod: Boolean,
        minDays: Int?,
    ): Long? {
        return if (menstrualPeriod) {
            DateUtils.calculateGestationPastMonths(System.currentTimeMillis(), 287)
        } else {
            if (minDays != null) {
                if (minDays > 0) {
                    val calendar = Calendar.getInstance()
                    calendar.add(Calendar.DAY_OF_MONTH, -minDays)
                    return calendar.timeInMillis
                } else {
                    return null
                }
            } else {
                return minDays
            }
        }
    }

    fun getMaxDateLimit(maxDays: Int?): Long? {
        if (maxDays != null) {
            if (maxDays > 0) {
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.DAY_OF_MONTH, maxDays)
                return calendar.timeInMillis
            } else {
                return null
            }
        } else {
            return maxDays
        }
    }

    fun getMaxDateLimit(
        menstrualPeriod: Boolean,
        minDays: Long?,
    ): Long? {
        return if (menstrualPeriod) {
            DateUtils.calculateGestationPastMonths(System.currentTimeMillis(), 287)
        } else {
            if (minDays != null && minDays > 0) {
                return minDays
            } else {
                return null
            }
        }
    }

    fun convertAnyToString(
        value: Any?,
        context: Context,
    ): String =
        when (value) {
            is String -> {
                value
            }

            is List<*> -> {
                if (value.all { it is String }) {
                    (value as List<String>).joinToString(", ")
                } else {
                    context.getString(R.string.separator_double_hyphen)
                }
            }

            is Boolean -> {
                booleanToYesNo(value, context)
            }

            null -> {
                context.getString(R.string.separator_double_hyphen)
            }

            else -> {
                context.getString(R.string.separator_double_hyphen)
            }
        }

    private fun booleanToYesNo(
        value: Boolean,
        context: Context,
    ): String = if (value) context.getString(R.string.yes) else context.getString(R.string.no)

    fun convertAnyToListOfString(value: Any?): List<String?> =
        when (value) {
            is String -> listOf(value)
            is List<*> -> value.filterIsInstance<String?>()
            else -> emptyList()
        }

    fun combineText(
        items: List<String?>?,
        notes: String?,
        nullHandleString: String,
    ): String {
        val combinedText = StringBuilder()
        items?.filterNotNull()?.takeIf { it.isNotEmpty() }?.joinToString(separator = ", ")?.let {
            combinedText.append(it)
        }
        if (!notes.isNullOrEmpty()) {
            if (combinedText.isNotEmpty()) {
                combinedText.append(" - ")
            }
            combinedText.append(notes)
        }
        return if (combinedText.isNotEmpty()) combinedText.toString() else nullHandleString
    }

    fun composeLabelName(
        name: String,
        status: String?,
        context: Context,
    ): String =
        if (!(status.isNullOrEmpty())) {
            context.getString(R.string.patient_status_append, name, status.trim())
        } else {
            name
        }

    fun extractNumber(input: String): Int = input.split(" ").getOrNull(0)?.toIntOrNull() ?: 0

    fun birthWeight(
        kg: Double,
        context: Context,
    ): String {
        val grams = (kg * 1000).toInt()
        return when {
            grams < 1000 -> context.getString(R.string.elbw)
            grams < 1500 -> context.getString(R.string.vlbw)
            grams < 2500 -> context.getString(R.string.lbw)
            grams in 2500..4000 -> context.getString(R.string.nbw)
            grams > 4000 -> context.getString(R.string.hbw)
            else -> ""
        }
    }

    fun isMandateOrNot(dateOfBirth: String): String {
        if (dateOfBirth.isBlank()) return GONE
        val yearMonthWeek = DateUtils.getV2YearMonthAndWeek(dateOfBirth)
        val months = (yearMonthWeek.years * 12) + yearMonthWeek.months

        if (months >= 6) {
            return VISIBLE
        } else {
            return GONE
        }
    }

    fun formatConsent(consent: String): String = consent.replace("\\\"", "\"").replace("contenteditable=\"true\"", "")

    fun calculateBMI(map: HashMap<String, Any>): Double? {
        if (map.containsKey(Screening.Weight) &&
            map.containsKey(Screening.Height)
        ) {
            var height: Double? = null
            val weight = fetchValue(map, Screening.Weight)
            if (map[Screening.Height] is Map<*, *>) {
                val heightMap = map[Screening.Height] as Map<*, *>
                if (heightMap.containsKey(Screening.Feet) && heightMap.containsKey(Screening.Inches)) {
                    val feet = heightMap[Screening.Feet] as Double
                    val inches = heightMap[Screening.Inches] as Double
                    height = (feet * 12) + inches
                }
            } else {
                height = fetchValue(map, Screening.Height)
            }
            height?.let {
                val bmiValue = getBMIForNcd(it, weight)?.toDoubleOrNull()
                val formattedValue = String.format(Locale.US, "%.2f", bmiValue).toDouble()
                map[Screening.BMI] = formattedValue
                return formattedValue
            }
        } else {
            map.remove(Screening.BMI)
        }
        return null
    }

    private fun fetchValue(
        map: HashMap<String, Any>,
        params: String,
    ): Double =
        if (map[params] is String) {
            (map[params] as String).toDouble()
        } else {
            map[params] as Double
        }

    fun calculateAverageBloodPressure(
        resultMap: HashMap<String, Any>,
        addDateTime: Boolean = false,
    ) {
        if (resultMap.containsKey(Screening.BPLog_Details)) {
            val actualMapList = resultMap[Screening.BPLog_Details]
            if (actualMapList is ArrayList<*>) {
                var systolic = 0.0
                var diastolic = 0.0
                var enteredBGCount = 0
                actualMapList.forEach { map ->
                    val sys = getSystolicValue(map)
                    val dia = getDiastolicValue(map)
                    if (sys > 0 && dia > 0) {
                        enteredBGCount++
                        systolic += sys
                        diastolic += dia
                    }
                }
                val finalSys = (systolic / enteredBGCount).roundToInt()
                val finalDia = (diastolic / enteredBGCount).roundToInt()
                resultMap[Screening.Avg_Systolic] = finalSys
                resultMap[Screening.Avg_Diastolic] = finalDia
                if (addDateTime) {
                    resultMap[Screening.BPTakenOn] = DateUtils.getTodayDateDDMMYYYY()
                }
                resultMap[Screening.Avg_Blood_pressure] = ("$finalSys/$finalDia")
                resultMap[Screening.BPLog_Details] = parsedList(actualMapList)
            }
        }
    }

    private fun parsedList(actualList: ArrayList<*>): ArrayList<*> {
        try {
            val modifiedList = ArrayList<HashMap<String, String>>()
            actualList.forEachIndexed { _, any ->
                (any as? BPModel?)?.let { record ->
                    val data = HashMap<String, String>()
                    record.systolic?.let { sys ->
                        data[Screening.Systolic] = parseDouble(sys)
                    }
                    record.diastolic?.let { dia ->
                        data[Screening.Diastolic] = parseDouble(dia)
                    }
                    record.pulse?.let { pul ->
                        data[Screening.Pulse] = parseDouble(pul)
                    }
                    if (data.isNotEmpty()) {
                        modifiedList.add(data)
                    }
                }
            }
            return modifiedList.ifEmpty { actualList }
        } catch (_: Exception) {
            return actualList
        }
    }

    fun parseDouble(dValue: Double): String = dValue.toString().replace(".0", "")

    private fun getSystolicValue(map: Any?): Double {
        var returnValue = 0.0
        if (map is Map<*, *> && map.containsKey(Screening.Systolic)) {
            returnValue = map[Screening.Systolic] as Double
        } else if (map is BPModel) {
            map.systolic?.let {
                returnValue = it
            }
        }
        return returnValue
    }

    private fun getDiastolicValue(map: Any?): Double {
        var returnValue = 0.0
        if (map is Map<*, *> && map.containsKey(Screening.Diastolic)) {
            returnValue = map[Screening.Diastolic] as Double
        } else if (map is BPModel) {
            map.diastolic?.let {
                returnValue = it
            }
        }
        return returnValue
    }

    fun mentalHealthKey(type: String): String {
        var key = Screening.MentalHealthDetails
        if (type.equals(AssessmentDefinedParams.PHQ9, true)) {
            key = AssessmentDefinedParams.PHQ9_Mental_Health
        } else if (type.equals(AssessmentDefinedParams.GAD7, true)) {
            key = AssessmentDefinedParams.GAD7_Mental_Health
        }
        return key
    }

    fun calculatePHQScore(
        map: HashMap<String, Any>,
        type: String = PHQ4,
    ): Int {
        val key = mentalHealthKey(type)
        if (map.containsKey(key)) {
            val phqMap = ArrayList<HashMap<String, Any>>()
            var phqScore = 0
            val mentalHealthResultMap = map[key]
            if (mentalHealthResultMap is Map<*, *>) {
                mentalHealthResultMap.keys.forEach { mapKey ->
                    val optionsMap = HashMap<String, Any>()
                    val actualValue = mentalHealthResultMap[mapKey]
                    optionsMap[Screening.MHQuestion] = mapKey as String
                    if (actualValue is HashMap<*, *>) {
                        (actualValue[mentalHealthScore] as? Double)?.toInt()?.let {
                            phqScore += it
                            optionsMap[mentalHealthScore] = it
                        }
                        optionsMap[Screening.Question_Id] =
                            actualValue[Screening.Question_Id] as Long
                        optionsMap[Screening.Answer_Id] =
                            actualValue[Screening.Answer_Id] as Long
                        optionsMap[Screening.MHAnswer] =
                            actualValue[Screening.MHAnswer] as String
                        optionsMap[Screening.Display_Order] =
                            actualValue[Screening.Display_Order] as Long
                        phqMap.add(optionsMap)
                    }
                }
            }
            applyScores(type, map, phqMap, phqScore)
            return phqScore
        }
        return 0
    }

    private fun applyScores(
        type: String,
        map: HashMap<String, Any>,
        phqMap: ArrayList<HashMap<String, Any>>,
        phqScore: Int,
    ) {
        when (type) {
            PHQ4 -> {
                map[Screening.PHQ4_Score] = phqScore
                map[Screening.RiskLevel] = getPhQ4RiskLevel(phqScore)
                map[Screening.MentalHealthDetails] = phqMap
            }

            AssessmentDefinedParams.PHQ9 -> {
                map[AssessmentDefinedParams.PHQ9_Score] = phqScore
                map[AssessmentDefinedParams.PHQ9_Risk_Level] = getPhQ4RiskLevel(phqScore)
                map[AssessmentDefinedParams.PHQ9_Mental_Health] = phqMap
                if (map.containsKey(Screening.MentalHealthDetails)) {
                    map.remove(Screening.MentalHealthDetails)
                }
            }

            AssessmentDefinedParams.GAD7 -> {
                map[AssessmentDefinedParams.GAD7_Score] = phqScore
                map[AssessmentDefinedParams.GAD7_Risk_Level] = getPhQ4RiskLevel(phqScore)
                map[AssessmentDefinedParams.GAD7_Mental_Health] = phqMap
                if (map.containsKey(Screening.MentalHealthDetails)) {
                    map.remove(Screening.MentalHealthDetails)
                }
            }
        }
    }

    private fun getPhQ4RiskLevel(phq4Score: Int): String =
        when (phq4Score) {
            4, 5 -> Screening.Mild
            6, 7, 8 -> Screening.Moderate
            0, 1, 2, 3 -> Screening.Normal
            else -> Screening.Severe
        }

    fun getBMIInformation(
        context: Context,
        bmi: Double?,
    ): Pair<String, Int>? {
        bmi?.let {
            if (bmi <= 18.49) {
                return Pair(
                    first = context.getString(R.string.under_weight),
                    second = R.color.bmi_under_weight,
                )
            } else if (bmi in 18.50..24.99) {
                return Pair(
                    first = context.getString(R.string.normal_weight),
                    second = R.color.bmi_normal_weight,
                )
            } else if (bmi in 25.00..29.99) {
                return Pair(
                    first = context.getString(R.string.over_weight),
                    second = R.color.bmi_over_weight,
                )
            } else if (bmi in 30.00..34.99) {
                return Pair(
                    first = context.getString(R.string.obese),
                    second = R.color.bmi_obese,
                )
            } else if (bmi >= 35.00) {
                return Pair(
                    first = context.getString(R.string.extremely_obese),
                    second = R.color.bmi_extremely_obese,
                )
            } else {
                return null
            }
        }
        return null
    }

    fun getIdentityDisplayName(identityType: String?): String {
        if (identityType == null) {
            return ""
        }
        val identityTypes = SecuredPreference.getIdentityTypes()
        return identityTypes?.find { identityType == it.value }?.name ?: ""
    }

    fun getGlucoseUnit(
        glucoseUnit: String?,
        withoutBracket: Boolean,
    ): String =
        if (glucoseUnit.isNullOrBlank()) {
            ""
        } else if (withoutBracket) {
            "$glucoseUnit"
        } else {
            "($glucoseUnit)"
        }

    fun parseRequest(
        generalDetails: String,
        screeningDetails: String,
        userId: String?,
    ): HashMap<String, Any>? {
        val generalData: Map<String, Any>? =
            StringConverter.convertStringToMap(generalDetails)
        (StringConverter.convertStringToMap(screeningDetails))?.let { map ->
            HashMap(map).let {
                setType(it, generalData)
                handleBPLogs(it)
                handlePregnancyAnc(it)
                updateGlucoseData(it)
                it[Screening.UserId] = userId
                return it
            }
        }

        return null
    }

    fun parseRequest(
        generalDetails: String,
        screeningDetails: String,
        isOffline: Boolean,
    ): HashMap<String, Any>? {
        val generalData: Map<String, Any>? =
            StringConverter.convertStringToMap(generalDetails)
        (StringConverter.convertStringToMap(screeningDetails))?.let { map ->
            HashMap(map).let {
                setType(it, generalData)

                if (!it.containsKey(DefinedParams.UNIT_MEASUREMENT)) {
                    it[DefinedParams.UNIT_MEASUREMENT] = DefinedParams.UNIT_MEASUREMENT_METRIC_TYPE
                }
                it[DefinedParams.IS_OFFLINE] = isOffline
                if (!it.containsKey(DefinedParams.UNIT_MEASUREMENT_KEY)) {
                    it[DefinedParams.UNIT_MEASUREMENT_KEY] = DefinedParams.UNIT_MEASUREMENT_METRIC_TYPE
                }
                handleBPLogs(it)
                updateGlucoseData(it)
                return it
            }
        }

        return null
    }

    private fun handlePregnancyAnc(givenMap: HashMap<String, Any>) {
        if (givenMap.containsKey(Screening.pregnancyAnc) && givenMap[Screening.pregnancyAnc] is Map<*, *>) {
            (givenMap[Screening.pregnancyAnc] as Map<*, *>?)?.let { ancMap ->
                if (ancMap.containsKey(Screening.PregnancySymptoms) && ancMap[Screening.PregnancySymptoms] is List<*>) {
                    (ancMap[Screening.PregnancySymptoms] as? ArrayList<*>)?.forEach {
                        if (it is LinkedTreeMap<*, *> && it.contains(DefinedParams.CULTURE_VALUE)) {
                            it.remove(DefinedParams.CULTURE_VALUE)
                        }
                    }
                }
            }
        }
    }

    private fun setType(
        hashMap: HashMap<String, Any>,
        generalData: Map<String, Any>?,
    ) {
        generalData?.forEach { (key, value) ->
            when (key) {
                CategoryDisplayName, CategoryDisplayType, SiteName, userSiteId -> Unit

                // Skip these keys
                CategoryType -> hashMap[Type] = value

                // Change key from "categoryType" to "type"
                otherType -> hashMap[key] = value

                siteId -> hashMap[siteId] = value

                else -> hashMap[key] = value
            }
        }
    }

    private fun handleBPLogs(map: HashMap<String, Any>) {
        try {
            val bpLog = map[Screening.bp_log] as? MutableMap<String, Any>?
            bpLog?.let { log ->
                val logDetail =
                    log.entries.first { (key, _) -> key == Screening.BPLog_Details }.value as? java.util.ArrayList<*>
                val newList = ArrayList<HashMap<String, String>>()
                logDetail?.forEachIndexed { _, any ->
                    (any as? Map<*, *>?)?.let { record ->
                        val data = HashMap<String, String>()
                        (record[Screening.Systolic] as? Double?)?.let { sys ->
                            data[Screening.Systolic] = CommonUtils.parseDouble(sys)
                        }
                        (record[Screening.Diastolic] as? Double?)?.let { dia ->
                            data[Screening.Diastolic] = CommonUtils.parseDouble(dia)
                        }
                        (record[Screening.Pulse] as? Double?)?.let { pul ->
                            data[Screening.Pulse] = CommonUtils.parseDouble(pul)
                        }
                        if (data.isNotEmpty()) {
                            newList.add(data)
                        }
                    }
                }
                if (newList.isNotEmpty()) {
                    log[Screening.BPLog_Details] = newList
                }
            }
        } catch (_: Exception) {
            // Catch Block
        }
    }

    private fun updateGlucoseData(givenMap: HashMap<String, Any>) {
        if (givenMap.containsKey(Screening.GlucoseLog) && givenMap[Screening.GlucoseLog] is Map<*, *>) {
            (givenMap[Screening.GlucoseLog] as Map<*, *>?)?.let { map ->
                updateGlucoseLog(givenMap, map)
            }
        }
    }

    private fun updateGlucoseLog(
        hashMap: HashMap<String, Any>,
        map: Map<*, *>,
    ) {
        var isChanged = false
        val subMap = HashMap(map)
        if (!subMap.containsKey(Screening.Glucose_Value) &&
            subMap.containsKey(
                lastMealTime,
            )
        ) {
            isChanged = true
            subMap.remove(key = lastMealTime)
        }
        if (subMap.containsKey(Screening.Glucose_Value) &&
            !subMap.containsKey(Screening.BloodGlucoseID + Screening.unitMeasurement_KEY)
        ) {
            isChanged = true
            subMap[Screening.BloodGlucoseID + Screening.unitMeasurement_KEY] =
                Screening.mmoll
        }
        if (subMap.containsKey(Screening.diabetes) && subMap[Screening.diabetes] is List<*>) {
            (subMap[Screening.diabetes] as? ArrayList<*>)?.forEach {
                if (it is LinkedTreeMap<*, *> && it.contains(DefinedParams.CULTURE_VALUE)) {
                    it.remove(DefinedParams.CULTURE_VALUE)
                }
            }
        }
        if (isChanged) {
            hashMap[Screening.GlucoseLog] = subMap
        }
    }

    fun getBMIForNcd(
        heightInCM: Double,
        weight: Double,
        context: Context? = null,
    ): String? {
        val heightInMeter = heightInCM / 100
        val bmi = weight / (heightInMeter * heightInMeter)
        if (bmi.isInfinite() || bmi.isNaN()) {
            return context?.getString(R.string.hyphen_symbol)
        }
        return String.format(Locale.US, "%.2f", bmi)
    }

    fun cvdRiskColorCode(
        score: Double,
        context: Context,
    ): Int =
        when {
            score < Screening.very_low_risk_limit -> context.getColor(R.color.very_low_risk_color)
            score < Screening.low_risk_limit -> context.getColor(R.color.low_risk_color)
            score < Screening.medium_risk_limit -> context.getColor(R.color.medium_risk_color)
            score < Screening.medium_high_risk_limit -> context.getColor(R.color.medium_high_risk_color)
            else -> context.getColor(R.color.high_risk_color)
        }

    fun cvdRiskColorCode(
        score: Long,
        context: Context,
    ): Int =
        when {
            score < Screening.very_low_risk_limit -> context.getColor(R.color.very_low_risk_color)
            score < Screening.low_risk_limit -> context.getColor(R.color.low_risk_color)
            score < Screening.medium_risk_limit -> context.getColor(R.color.medium_risk_color)
            score < Screening.medium_high_risk_limit -> context.getColor(R.color.medium_high_risk_color)
            else -> context.getColor(R.color.high_risk_color)
        }

    fun requestFrom(): String = SPICE.SIERRA_LEONE.name

    fun getListActual(map: Any?): String? {
        val mapData = map as? Map<*, *> ?: return null
        return if (parseUserLocale() == DefinedParams.EN) {
            mapData[DefinedParams.NAME] as? String
        } else {
            (mapData[DefinedParams.CULTURE_VALUE] as? String)?.takeIf { it.isNotEmpty() }
                ?: (mapData[DefinedParams.NAME] as? String)
        }
    }

    fun isNurse(): Boolean {
        val userRole = SecuredPreference.getUserDetails()?.roles?.joinToString { it.name }
        if (userRole != null) {
            return userRole.contains(RoleConstant.NURSE)
        }
        return false
    }

    fun isNURSE(): Boolean {
        val userRole = SecuredPreference.getUserDetails()?.roles?.joinToString { it.name }
        if (userRole != null) {
            return userRole.contains(RoleConstant.NURSE)
        }
        return false
    }

    fun getErrorMessage(errorBody: ResponseBody?): String? {
        if (errorBody == null) {
            return null
        }
        return try {
            val errorResponse = Gson().fromJson(errorBody.string(), ErrorResponse::class.java)
            return errorResponse.message
        } catch (_: Exception) {
            null
        }
    }

    fun capitalize(str: String): String {
        val words = str.lowercase().split(" ")
        val sb = StringBuilder()
        words.forEach {
            if (it != "") {
                sb.append(it[0].uppercase()).append(it.substring(1))
            }
            sb.append(" ")
        }
        return sb.toString().trim { it <= ' ' }
    }

    fun isFo(): Boolean = SecuredPreference.getUserDetails()?.roles?.any { it.name == FO } == true

    fun isPo(): Boolean = SecuredPreference.getUserDetails()?.roles?.any { it.name == PO } == true

    fun isFoOrPo(): Boolean = isFo() || isPo()

    /**
     * CHCP shares the FO/PO offline "My Patients" flow (member search, add member, NCD
     * assessment/referral) while behaving like a nurse elsewhere.
     */
    fun isFoPoOrChcp(): Boolean = isFoOrPo() || isCHCP()

    /**
     * Whether Edit should be shown for this household member.
     *
     * FO/PO/CHCP may edit only members they registered ([createdBySpiceUserId] matching the
     * logged-in Spice user). Other roles keep the previous active-only behaviour.
     */
    fun canEditHouseholdMember(
        isActive: Boolean,
        createdBySpiceUserId: Long?,
    ): Boolean {
        if (!isActive) return false
        if (!isFoPoOrChcp()) return true
        val creatorId = createdBySpiceUserId ?: return false
        if (creatorId <= 0L) return false
        return creatorId == SecuredPreference.getUserId()
    }

    fun parseUserLocale(): String {
        val preference = SecuredPreference.getCultureName()
        return when {
            preference.contains(DefinedParams.EN_LOCALE, ignoreCase = true) -> {
                DefinedParams.EN
            }

            preference.contains(DefinedParams.SW_LOCALE, ignoreCase = true) -> {
                DefinedParams.SW
            }

            preference.contains(DefinedParams.BN_LOCALE, ignoreCase = true) -> {
                DefinedParams.BN
            }

            else -> {
                DefinedParams.EN
            }
        }
    }

    fun checkIfTranslationEnabled(name: String): Boolean = name.contains(DefinedParams.BN_LOCALE, ignoreCase = true)

    fun getAgeInYearsByDOB(dob: String): Int {
        if (dob.isBlank()) return 0
        return try {
            val formatter = DateTimeFormatter
                .ofPattern(DateUtils.DATE_ddMMyyyy)
                .withLocale(Locale.ENGLISH)
            val birthDate = LocalDate.parse(dob, formatter)
            val currentDate = LocalDate.now()
            Period.between(birthDate, currentDate).years
        } catch (_: Exception) {
            0
        }
    }

    fun applyInsets(
        activity: Activity,
        root: View,
        fakeStatusBar: View? = null,
        fakeNavBar: View? = null,
        isLightStatusBar: Boolean = true,
        isLightNavigationBar: Boolean = true,
        imeInset: ImeInset? = null,
    ) {
        val window = activity.window
        val decorView = window.decorView
        // 1. Enable Edge-to-Edge
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // 2. Status Bar and navigation bar fully transparent
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT

        // 4. Disable Contrast Enforcements (Android 10+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }

        // 4. Set status bar and navigation bar colors as per light or dark
        // Since getting the controller is little delayed,
        // doing it on post call so that the view is rendered already before accessing
        decorView.post {
            val controller = WindowCompat.getInsetsController(window, decorView)
            controller.isAppearanceLightStatusBars = isLightStatusBar
            controller.isAppearanceLightNavigationBars = isLightNavigationBar
        }

        // 5. Notch/Cutout handling (Android 9+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        // 6. Dynamic Sizing Listener
        ViewCompat.setOnApplyWindowInsetsListener(decorView) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val isImeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val displayCutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout())

            // 1. Status Bar always stays the same height
            fakeStatusBar?.updateLayoutParams {
                height = systemBars.top
            }

            // 2. Nav Bar logic:
            // While the IME is up this strip stands in for the keyboard area, so it takes
            // the IME height and a backdrop of its own. Reserving the space through this
            // view rather than as padding on the root keeps the region inside something we
            // paint; as root padding it fell outside every child and exposed the root's
            // white background for as long as the IME took to render.
            val reserveImeSpace = isImeVisible && imeInset?.consumeImeInsets() == true
            fakeNavBar?.apply {
                updateLayoutParams {
                    height = if (reserveImeSpace) ime.bottom else systemBars.bottom
                }
                setBackgroundResource(
                    if (reserveImeSpace) {
                        R.color.ime_reserved_background
                    } else {
                        R.color.nav_bar_color
                    },
                )
            }

            // 3. Landscape Safety: Apply horizontal padding to the root container
            // This ensures content doesn't sit under the side-nav-bar or the notch
            root.setPadding(
                systemBars.left + displayCutout.left,
                0,
                systemBars.right + displayCutout.right,
                0,
            )

            insets
        }
    }

    fun getTitle(
        formLayout: FormLayout,
        translate: Boolean,
    ): String {
        val titleModel = formLayout.titles?.first()

        if (titleModel != null) {
            return if (translate) {
                titleModel.titleCulture ?: titleModel.title
            } else {
                titleModel.title
            }
        }

        return if (translate) {
            formLayout.titleCulture ?: formLayout.title
        } else {
            formLayout.title
        }
    }

    fun isHealthEducator(): Boolean {
        val userRole = SecuredPreference.getUserDetails()?.roles?.joinToString { it.name }
        if (userRole != null) {
            return userRole.contains(HEALTH_EDUCATOR) || userRole.contains(HE)
        }
        return false
    }

    fun isTeleCounselor(): Boolean =
        SecuredPreference.getUserDetails()?.roles?.any { role ->
            role.name == TECHNICAL_TELECOUNSELOR || role.name == NON_TECHNICAL_TELECOUNSELOR
        } ?: false

    /**
     * Roles whose Tele Support tabs are the online follow-up list (Nurse, Health Educator,
     * Telecounsellor).
     */
    fun isTeleSupportListUser(): Boolean = isHealthEducator() || isNurse() || isTeleCounselor()

    /**
     * Whether the backend enabled the v2 (cfr-service) Tele Support follow-up list, with calls
     * made today applied from the device. Checks the flag only; callers decide which users it
     * applies to.
     */
    fun isFollowUpListV2Enabled(): Boolean = SecuredPreference.isFeatureEnabled(FeatureFlag.FOLLOW_UP_LIST_V2)

    /**
     * Whether the backend enabled sending a copy of the app data from the Support dialog.
     */
    fun isSendAppDataToSupportEnabled(): Boolean = SecuredPreference.isFeatureEnabled(FeatureFlag.SEND_APP_DATA_TO_SUPPORT)

    fun isCHCP(): Boolean {
        val userRole = SecuredPreference.getUserDetails()?.roles?.joinToString { it.name }
        if (userRole != null) {
            return userRole.contains(COMMUNITY_HEALTH_CARE_PROVIDER) || userRole.contains(CHCP)
        }
        return false
    }

    fun getGenderConstant(gender: String?): String {
        if (gender == null) {
            return ""
        }
        return when (gender.lowercase()) {
            DefinedParams.FEMALE.lowercase() -> "F"
            DefinedParams.MALE.lowercase() -> "M"
            DefinedParams.OTHER.lowercase() -> "O"
            else -> ""
        }
    }

    fun ensurePhoneNumberCategoryIfMissing(
        bioData: MutableMap<String, Any>,
        fieldKey: String,
    ) {
        if (!bioData.containsKey(fieldKey)) {
            bioData[fieldKey] = ""
        }
    }

    fun addValuesInJSON(
        jsonString: String,
        key: String,
        value: Any,
        parentKey: String? = null,
    ): String {
        val jsonObject = JSONObject(jsonString)
        // Get the parent JSON object (e.g., "bioData")
        if (!parentKey.isNullOrEmpty()) {
            if (jsonObject.has(parentKey)) {
                val parentObject = jsonObject.getJSONObject(parentKey)
                parentObject.put(key, value) // Add key-value inside parent object
            }
        } else {
            jsonObject.put(key, value)
        }
        return jsonObject.toString() // Convert back to JSON string
    }

    fun getCallType(selectedTab: String?): String? = selectedTab

    fun getSpannableString(
        clickableSpan: ClickableSpan,
        text: String,
        startIndex: Int = 0,
    ): CharSequence {
        val spannableString =
            SpannableString(text)

        spannableString.setSpan(
            clickableSpan,
            startIndex,
            spannableString.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
        )

        return spannableString
    }

    fun formatGlucoseData(
        glucoseType: String?,
        glucoseValue: Double?,
        hba1c: Double?,
        ogtt: Double?,
    ): String {
        val result = StringBuilder()

        glucoseValue?.let { result.append("$glucoseType-$it $mmoll, ") }
        hba1c?.let { result.append("${DefinedParams.HBA1C}-$it %, ") }
        ogtt?.let { result.append("OGTT-$it $mmoll, ") }

        // Remove the last comma and space if there's any content
        if (result.isNotEmpty()) {
            result.setLength(result.length - 2)
        }

        return result.toString()
    }

    fun checkIsLargeTablet(context: Context): Boolean {
        val res = context.resources?.getBoolean(R.bool.isLargeTablet)
        return res ?: false
    }

    /**
     * Formats count w.r.t to current locale.
     */
    fun formatCountForCurrentLocale(count: Int): String =
        if (parseUserLocale() == DefinedParams.BN) {
            NumberFormat.getIntegerInstance(Locale.forLanguageTag("bn-BD")).format(count)
        } else {
            count.toString()
        }

    /**
     * Copies [text] to the clipboard under [label].
     *
     * Android 13+ shows its own confirmation when the clipboard changes, so [copiedMessage] is
     * only shown as a toast on older versions to avoid a duplicate message.
     */
    fun copyToClipboard(
        context: Context,
        label: String,
        text: String,
        copiedMessage: String,
    ) {
        val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, copiedMessage, Toast.LENGTH_SHORT).show()
        }
    }

    fun convertType(input: Any?): Long =
        when (input) {
            is Int -> input.toLong()
            is Double -> input.toLong()
            is Long -> input
            else -> input.toString().toLong()
        }
}

/**
 * Interface for IME inset handling
 */
interface ImeInset {
    /**
     * Method returns whether to consume ime insets or not.
     */
    fun consumeImeInsets(): Boolean
}
