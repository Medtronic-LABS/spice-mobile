package com.mdtlabs.ncd.data.model

data class CountryResponse(
    val _id: String,
    val name: String,
    val user: ArrayList<UsersResponse>,
    val country_code: String
)