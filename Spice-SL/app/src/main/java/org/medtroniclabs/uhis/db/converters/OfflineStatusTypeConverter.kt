package org.medtroniclabs.uhis.db.converters

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.medtroniclabs.uhis.data.DiseaseConditionItems
import org.medtroniclabs.uhis.data.offlinesync.model.FollowUpCallStatus
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineSyncStatus
import org.medtroniclabs.uhis.db.entity.MemberAssessmentObservations
import org.medtroniclabs.uhis.ui.assessment.referrallogic.utils.ReferralStatus
import java.lang.reflect.Type

class OfflineStatusTypeConverter {
    // Gson instances are documented as thread-safe and are meant to be built once and reused - every
    // method below used to construct a fresh Gson() per call instead, paying its full type-adapter
    // factory setup and (for MemberAssessmentObservations especially) a cold reflection-discovery
    // pass on every single row. That was measured costing ~3.9s of a ~5s phase for 6058 rows during
    // first-time sync (UHIS-2678 investigation) - sharing one instance fixes it for every entity
    // that uses this converter, not just that one path.
    private val gson = Gson()

    @TypeConverter
    fun fromOfflineSyncStatus(syncStatus: OfflineSyncStatus): String = syncStatus.name

    @TypeConverter
    fun toOfflineSyncStatus(syncStatusString: String): OfflineSyncStatus = OfflineSyncStatus.valueOf(syncStatusString)

    @TypeConverter
    fun fromReferralStatus(referralStatus: ReferralStatus): String = referralStatus.name

    @TypeConverter
    fun toReferralStatus(referralStatusString: String): ReferralStatus = ReferralStatus.valueOf(referralStatusString)

    @TypeConverter
    fun fromString(value: String?): ArrayList<String>? {
        val listType: Type = object : TypeToken<ArrayList<String>?>() {}.type
        return value?.let { gson.fromJson(value, listType) }
    }

    @TypeConverter
    fun fromArrayList(list: ArrayList<String>?): String? = list?.let { gson.toJson(list) }

    @TypeConverter
    fun fromStringNullableItems(value: String?): ArrayList<String?>? {
        val listType: Type = object : TypeToken<ArrayList<String?>?>() {}.type
        return value?.let { gson.fromJson(value, listType) }
    }

    @TypeConverter
    fun fromNullableItemsArrayList(list: ArrayList<String?>?): String? = list?.let { gson.toJson(list) }

    @TypeConverter
    fun fromDiseaseConditionString(value: String?): ArrayList<DiseaseConditionItems>? {
        val listType: Type = object : TypeToken<ArrayList<DiseaseConditionItems?>?>() {}.type
        return value?.let { gson.fromJson(value, listType) }
    }

    @TypeConverter
    fun fromDiseaseConditionArrayList(list: ArrayList<DiseaseConditionItems>?): String? = list?.let { gson.toJson(list) }

    @TypeConverter
    fun fromFollowUpCallStatus(callStatus: FollowUpCallStatus): String = callStatus.name

    @TypeConverter
    fun toFollowUpCallStatus(status: String): FollowUpCallStatus = FollowUpCallStatus.valueOf(status)

    @TypeConverter
    fun toLongList(value: String?): ArrayList<Long>? {
        if (value.isNullOrBlank()) return null
        val listType: Type = object : TypeToken<ArrayList<Long>>() {}.type
        return gson.fromJson(value, listType)
    }

    @TypeConverter
    fun fromLongList(list: ArrayList<Long>?): String? {
        if (list == null) return null
        return gson.toJson(list)
    }

    @TypeConverter
    fun fromMemberAssessmentObservations(observations: MemberAssessmentObservations?): String? = observations?.let { gson.toJson(it) }

    @TypeConverter
    fun toMemberAssessmentObservations(value: String?): MemberAssessmentObservations? =
        value?.let { gson.fromJson(it, MemberAssessmentObservations::class.java) }
}
