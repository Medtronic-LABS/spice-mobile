package com.mdtlabs.ncd.common

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mdtlabs.ncd.common.RoleName.HEALTH_SCREENER
import com.mdtlabs.ncd.common.RoleName.HEALTH_SCREENER_LABEL
import com.mdtlabs.ncd.data.model.ErrorResponse
import okhttp3.ResponseBody
import java.lang.reflect.Type
import java.text.SimpleDateFormat
import java.util.*


object StringConverter {

    const val DATE_FORMAT_ddMMyyyy = "dd-MM-yyyy"

    fun convertGivenStringToMap(data: String): Map<String, Any>? {
        return try {
            val gson = Gson()
            val type: Type = object : TypeToken<Map<String, Any>>() {}.type
            val map: Map<String, Any>? = gson.fromJson(data, type)
            map
        } catch (e: Exception) {
            null
        }
    }


    fun convertGivenMapToString(map: HashMap<*, *>?): String? {
        val gson = Gson()
        return gson.toJson(map)
    }

    fun getErrorMessage(errorBody: ResponseBody?): String? {
        if (errorBody == null)
            return null
        return try {
            val errorResponse =
                Gson().fromJson(errorBody.string(), ErrorResponse::class.java)
            errorResponse?.message
        } catch (e: Exception) {
            null
        }
    }


    fun getAgeInYearsDate(date: String): Int? {
        try {
            val defaultFormat = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
            val dateOfBirth = defaultFormat.parse(date)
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
        }catch (e:Exception){
            return null
        }
        return null
    }

    fun getRoleReadableName(role:String?): String? {
        return when(role){
            HEALTH_SCREENER -> HEALTH_SCREENER_LABEL
            else -> role
        }
    }

    fun getDateInStringFormat(date: Date): String?
    {
        try {
            val outputFormat = SimpleDateFormat("dd/MM/yy", Locale.ENGLISH)

            return outputFormat.format(date)

        } catch (e: Exception) {
            e.printStackTrace();
        }
        return null
    }
    fun getPhQ4ReadableName(score: Int): String {
        return when (score) {
            in 0..2 -> {
                "$score - Normal"
            }
            in 3..5 -> {
                "$score - Mild"
            }
            in 6..8 -> {
                "$score - Moderate"
            }
            in 9..12 -> {
                "$score - Severe"
            }
            else -> score.toString()
        }
    }


    fun getDateString(time: Long): String {
        val date = Date(time)
        val format = SimpleDateFormat("yyyy-dd-MM HH:mm:ss", Locale.ENGLISH)
        return format.format(date)
    }

}