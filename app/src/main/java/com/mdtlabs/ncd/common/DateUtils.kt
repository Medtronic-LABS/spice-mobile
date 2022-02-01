package com.mdtlabs.ncd.common

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {
    private const val DATE_FORMAT_ddMMyyyy = "dd-MM-yyyy"
    private const val DATE_FORMAT_ddMMyy = "dd/MM/yy"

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