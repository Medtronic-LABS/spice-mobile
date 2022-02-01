package com.mdtlabs.ncd.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mdtlabs.ncd.db.tables.ConsentEntity
import com.mdtlabs.ncd.db.tables.FormEntity
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.db.tables.MenuEntity

@Dao
interface MetaDataDAO {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFormEntries(formEntity: FormEntity)

    @Query("SELECT * FROM FormEntity where formType=:formType AND userId=:userId")
    suspend fun getFormBasedOnType(formType: String, userId: String): FormEntity

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsentFormHTMLRaw(consentEntity: ConsentEntity)

    @Query("SELECT * FROM ConsentEntity where formType=:formType AND userId=:userId")
    suspend fun getConsentHTMLRawString(formType: String, userId: String): ConsentEntity

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSiteDetails(siteEntity: List<SiteEntity>)

    @Query("SELECT * FROM SiteEntity Where userSite=:userSite AND userId=:userId")
    suspend fun getSiteEntityList(userSite: Boolean, userId: String): List<SiteEntity>

    @Query("SELECT * FROM SiteEntity Where userId=:userId")
    suspend fun getAccountSiteList(userId: String): List<SiteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMenus(menuEntity: List<MenuEntity>)

    @Query("DELETE FROM MenuEntity")
    suspend fun deleteAllMenu()

    @Query("SELECT * FROM MenuEntity Where role=:role AND userId=:userId")
    suspend fun getMenuListByRole(role: String, userId: String): List<MenuEntity>

    @Query("DELETE FROM SiteEntity")
    suspend fun deleteSiteList()

    @Query("DELETE FROM ConsentEntity")
    suspend fun deleteConsentEntry()

    @Query("DELETE FROM FormEntity")
    suspend fun deleteFormEntity()

    @Query("DELETE FROM RiskFactorEntity")
    suspend fun deleteRiskFactor()
}