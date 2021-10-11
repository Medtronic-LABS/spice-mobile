package com.mdtlabs.ncd.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mdtlabs.ncd.db.tables.ConsentEntity
import com.mdtlabs.ncd.db.tables.FormEntity

@Dao
interface MetaDataDAO {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFormEntries(formEntity: FormEntity)

    @Query("SELECT * FROM FormEntity where formType=:formType")
    suspend fun getFormBasedOnType(formType: String): FormEntity

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsentFormHTMLRaw(consentEntity: ConsentEntity)

    @Query("SELECT * FROM ConsentEntity")
    suspend fun getConsentHTMLRawString(): ConsentEntity
}