package com.mdtlabs.ncd.db

import androidx.room.TypeConverter
import com.google.gson.Gson

import com.google.gson.reflect.TypeToken
import com.mdtlabs.ncd.db.tables.LifeStyleAnswer
import java.lang.reflect.Type


class Converters {

    @TypeConverter
    fun fromString(value: String?): ArrayList<LifeStyleAnswer?>? {
        val listType: Type = object : TypeToken<ArrayList<LifeStyleAnswer?>?>() {}.type
        return Gson().fromJson(value, listType)
    }

    @TypeConverter
    fun fromArrayList(list: ArrayList<LifeStyleAnswer?>?): String? {
        val gson = Gson()
        return gson.toJson(list)
    }
}