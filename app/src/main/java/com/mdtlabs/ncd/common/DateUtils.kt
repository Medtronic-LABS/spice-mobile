package com.mdtlabs.ncd.common

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {
    private const val DATE_FORMAT_ddMMyyyy = "dd-MM-yyyy"
    private const val DATE_FORMAT_ddMMyy = "dd/MM/yy"

    fun getAgeInYears(date: String): Int? {
        try {
            val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZZZZZ", Locale.getDefault())
            val dateOfBirth = inputFormat.parse(date)
            dateOfBirth?.let {
                val dob = Calendar.getInstance()
                dob.time = dateOfBirth
                val today = Calendar.getInstance()
                var age = today[Calendar.YEAR] - dob[Calendar.YEAR]
                if (today[Calendar.DAY_OF_YEAR] < dob[Calendar.DAY_OF_YEAR]) {
                    age--
                }
                return age
            }
        } catch (e: Exception) {
            return null
        }
        return null
    }

    fun getDateInStringFormat(date: Date): String? {
        try {
            val outputFormat = SimpleDateFormat("dd/MM/yy", Locale.ENGLISH)

            return outputFormat.format(date)

        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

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
            "yyyy-MM-dd'T'HH:mm:ssZZZZZ",
            Locale.ENGLISH
        )
        return format.format(date)
    }

    fun getDateStringInFormat(input: String?): String {
        try {
            input?.let {
                if (it.isNotEmpty()) {
                    val inputFormat = SimpleDateFormat("dd/MM/yy", Locale.ENGLISH)
                    val date = inputFormat.parse(it)
                    date?.let {
                        val outputFormat =
                            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZZZZZ", Locale.ENGLISH)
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
}