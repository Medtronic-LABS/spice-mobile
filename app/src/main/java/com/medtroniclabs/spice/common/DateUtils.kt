package com.medtroniclabs.spice.common

import com.medtroniclabs.spice.custom.SecuredPreference
import java.text.SimpleDateFormat
import java.util.*

object DateUtils {
    const val DATE_FORMAT_ddMMyyyy = "dd-MM-yyyy"
    const val DATE_FORMAT_ddMMyy = "dd/MM/yy"
    const val DATE_FORMAT_ddMMyyHHmmss = "dd/MM/yy HH:mm"
    const val DATE_FORMAT_ddMMyy_GRAPH = "dd-MM-yy"
    const val DATE_FORMAT_yyyyMMddHHmmss = "yyyy-MM-dd'T'HH:mm:ss"
    const val DATE_FORMAT_yyyyMMddHHmmssSSS = "yyyy-MM-dd'T'HH:mm:ss.SSS"
    const val DATE_FORMAT_yyyyMMddHHmmssZZZZZ = "yyyy-MM-dd'T'HH:mm:ssZZZZZ"
    const val DATE_FORMAT_ddMMMyyyy = "dd MMM, yyyy"
    const val DATE_FORMAT_MMyyyy = "MM/yyyy"

    fun getTodayDateInMilliseconds(): Long {
        val calendar = Calendar.getInstance()

        calendar.set(Calendar.HOUR, 0)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    fun getDateString(time: Long): String {
        val date = Date(time)
        val format = SimpleDateFormat(
            DATE_FORMAT_yyyyMMddHHmmssZZZZZ,
           Locale.ENGLISH
        )
        return format.format(date)
    }
    fun getDateStringInFormat(input: String?): String {
        try {
            input?.let {
                if (it.isNotEmpty()) {
                    val inputFormat = SimpleDateFormat(DATE_FORMAT_ddMMyy, Locale.ENGLISH)
                    val date = inputFormat.parse(it)
                    date?.let {
                        val outputFormat =
                            SimpleDateFormat(DATE_FORMAT_yyyyMMddHHmmssZZZZZ, Locale.ENGLISH)
                        return outputFormat.format(date)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return ""
    }

    fun formatStringToDate(dateString: String): Date? {
        val defaultFormat = getDatePatternDDMMYY()
        return defaultFormat.parse(dateString)
    }

    fun getDatePatternDDMMYY() = SimpleDateFormat(DATE_FORMAT_ddMMyy, Locale.ENGLISH)

    fun convertDateTimeToDate(inputText: String?, inputFormat: String, outputFormat: String) : String {
        try {
            inputText?.let {
                if (it.isNotEmpty()) {
                    var userTimeZone: TimeZone? = null
                    if(inputFormat == DATE_FORMAT_yyyyMMddHHmmssZZZZZ)
                    {
                        var timeZoneInput = SecuredPreference.getTimeZoneId()
                        if(timeZoneInput.isNullOrEmpty())
                        {
                            timeZoneInput = "GMT${if(it.contains("+")) it.substring(it.indexOf("+"))
                            else it.substring(it.indexOf("-"))}"
                        }
                        userTimeZone = TimeZone.getTimeZone(timeZoneInput)
                    }
                    val sdfInput = SimpleDateFormat(inputFormat, Locale.ENGLISH)
                    if (userTimeZone != null)
                        sdfInput.timeZone = userTimeZone
                    val date = sdfInput.parse(it)
                    date?.let {
                        val sdfOutput = SimpleDateFormat(outputFormat, Locale.ENGLISH)
                        if (userTimeZone != null)
                            sdfOutput.timeZone = userTimeZone
                        return sdfOutput.format(date)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return ""

    }

    fun parseTextInUserTimeZone(inputText: String?, inputFormat: String, outputFormat: String) : String {
        try {
            val timeZoneInput = SecuredPreference.getTimeZoneId()
            inputText?.let {
                if (it.isNotEmpty() && timeZoneInput != null) {
                    val userTimeZone = TimeZone.getTimeZone(timeZoneInput)
                    val sdfInput = SimpleDateFormat(inputFormat, Locale.ENGLISH)
                    if (userTimeZone != null) {
                        sdfInput.timeZone = userTimeZone
                    }
                    val date = sdfInput.parse(it)
                    date?.let {
                        val sdfOutput = SimpleDateFormat(outputFormat, Locale.ENGLISH)
                        if (userTimeZone != null)
                            sdfOutput.timeZone = userTimeZone
                        return sdfOutput.format(date)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return ""

    }

    fun getYearMonthAndDate(dateString: String): Triple<Int?, Int?, Int?> {
        try {
            val date = formatStringToDate(dateString)
            date?.let {
                val cal = Calendar.getInstance()
                cal.time = date
                return Triple(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DATE))
            }
        }catch (exception:Exception){

        }
        return Triple(null, null, null)
    }

    fun getDatePatternDDMMYYYY() = SimpleDateFormat(DATE_FORMAT_ddMMyyyy, Locale.ENGLISH)

    fun getAge(dateOfBirth: String): String {
        var year = 0
        try {
            val sdf = SimpleDateFormat(DATE_FORMAT_ddMMyyyy, Locale.getDefault())
            val date = Calendar.getInstance()
            val today = Calendar.getInstance()

            sdf.parse(dateOfBirth)?.let {
                date.time = it
                year = today.get(Calendar.YEAR) - date.get(Calendar.YEAR)

                if ((date.get(Calendar.MONTH) > today.get(Calendar.MONTH)) ||
                    (date.get(Calendar.MONTH) == today.get(Calendar.MONTH)
                            && date.get(Calendar.DATE) > today.get(Calendar.DATE))
                ) {
                    year--
                }
            }

        } catch (ex: Exception) {
            ex.printStackTrace()
        } finally {

        }

        return if (year > 0) year.toString() else "0"
    }

    fun getDOBFromAge(ageInYrs: String): String {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR, 0)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        calendar.add(Calendar.YEAR, -(ageInYrs.toInt()))
        return getDatePatternDDMMYY().format(calendar.time)
    }

    fun getTodayDate_DDMMYYYY(): String {
        val calendar = Calendar.getInstance()
        return getDateString(calendar.time.time)
    }

    fun convertMilliSecondsToDate(milliSeconds: Long, format: String): String {
        val simpleDateFormat = SimpleDateFormat(format, Locale.getDefault())
        return simpleDateFormat.format(milliSeconds)
    }

    fun getLastRefillDate(input: String?): String {
        try {
            input?.let {
                if (it.isNotEmpty()) {
                    val inputFormat = SimpleDateFormat(DATE_FORMAT_yyyyMMddHHmmssZZZZZ, Locale.ENGLISH)
                    val date = inputFormat.parse(it)
                    date?.let {
                        val outputFormat =
                            SimpleDateFormat(DATE_FORMAT_ddMMMyyyy, Locale.ENGLISH)
                        return outputFormat.format(date)
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return ""
    }

    fun getCurrentDateTime(inputFormat: String) : String {
        val calendar = Calendar.getInstance()
        return SimpleDateFormat(inputFormat, Locale.ENGLISH).format(calendar.time)
    }

    fun parseDateWithTimeZone(inputFormat : String): SimpleDateFormat {
        val sdf = SimpleDateFormat(inputFormat, Locale.ENGLISH)
        SecuredPreference.getTimeZoneId()?.let {
            sdf.timeZone = TimeZone.getTimeZone("GMT$it")
        }
        return sdf
    }
}