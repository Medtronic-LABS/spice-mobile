package com.mdtlabs.ncd.common

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mdtlabs.ncd.common.RoleName.HEALTH_SCREENER
import com.mdtlabs.ncd.common.RoleName.HEALTH_SCREENER_LABEL
import com.mdtlabs.ncd.data.model.ErrorResponse
import okhttp3.ResponseBody
import java.lang.reflect.Type
import java.util.*


object StringConverter {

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

    fun getRoleReadableName(role:String?): String? {
        return when(role){
            HEALTH_SCREENER -> HEALTH_SCREENER_LABEL
            else -> role
        }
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
}