package com.medtroniclabs.spice.db.tables

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.io.Serializable

@Entity(tableName = "SiteEntity")
data class SiteEntity(
    @PrimaryKey
    var id: String,
    var name: String,
    var userSite: Boolean = false,
    var role: String? = null,
    var roleName:String?=null,
    var createdAt: Long = System.currentTimeMillis(),
    var userId: String,
    var tenantId: String,
    var isDefault: Boolean = false,
) : Serializable