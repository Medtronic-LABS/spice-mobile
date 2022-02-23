package com.mdtlabs.ncd.data.model

data class ScreeningDetailsModel(
    val country: String? = null,
    val county: String? = null,
    val sub_county: String? = null,
    val site: String? = null,
    val patient_id: String? = null,
    val category: String? = null,
    val type: String? = null,
    val first_name: String? = null,
    val middle_name: String? = null,
    val last_name: String? = null,
    val national_id: String? = null,
    val phone_number: String? = null,
    val phone_number_category: String? = null,
    val gender: String? = null,
    val date_of_birth: String? = null,
    val age: Double? = null,
    val height: Double? = null,
    val weight: Double? = null,
    val landmark: String? = null,
    val is_regular_smoker: String? = null,
    val message: String? = null,
    val _id: String? = null
)
