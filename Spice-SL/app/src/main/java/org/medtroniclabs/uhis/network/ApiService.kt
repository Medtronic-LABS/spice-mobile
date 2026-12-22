package org.medtroniclabs.uhis.network

import com.google.gson.JsonObject
import okhttp3.RequestBody
import okhttp3.ResponseBody
import org.medtroniclabs.uhis.data.APIResponse
import org.medtroniclabs.uhis.data.DispensePrescriptionRequest
import org.medtroniclabs.uhis.data.DispensePrescriptionResponse
import org.medtroniclabs.uhis.data.DispenseUpdateRequest
import org.medtroniclabs.uhis.data.DispenseUpdateResponse
import org.medtroniclabs.uhis.data.FormMetaRequest
import org.medtroniclabs.uhis.data.FormRequest
import org.medtroniclabs.uhis.data.FormResponse
import org.medtroniclabs.uhis.data.LoginResponse
import org.medtroniclabs.uhis.data.MetaDataResponse
import org.medtroniclabs.uhis.data.Prescription
import org.medtroniclabs.uhis.data.PrescriptionListRequest
import org.medtroniclabs.uhis.data.UserSymptomsEntity
import org.medtroniclabs.uhis.data.history.HistoryEntity
import org.medtroniclabs.uhis.data.medicalreview.ResLabTestRecommendations
import org.medtroniclabs.uhis.data.model.MedicalReviewBaseRequest
import org.medtroniclabs.uhis.data.model.PatientDataModel
import org.medtroniclabs.uhis.data.model.PatientDetailsFollowUp
import org.medtroniclabs.uhis.data.model.PatientListResModel
import org.medtroniclabs.uhis.data.model.RegisterCallRequest
import org.medtroniclabs.uhis.data.model.RegisterCallResponse
import org.medtroniclabs.uhis.data.model.RequestChangePassword
import org.medtroniclabs.uhis.data.model.RequestMemberDetails
import org.medtroniclabs.uhis.data.model.ResponseChangePassword
import org.medtroniclabs.uhis.data.model.SubVillage
import org.medtroniclabs.uhis.data.model.UpdatePatientCallRegister
import org.medtroniclabs.uhis.data.ncd.BPBGListModel
import org.medtroniclabs.uhis.data.ncd.DeviceDetails
import org.medtroniclabs.uhis.data.ncd.NCDDiagnosisRequestResponse
import org.medtroniclabs.uhis.data.ncd.NCDSupportRequest
import org.medtroniclabs.uhis.data.ncd.PatientVisitRequest
import org.medtroniclabs.uhis.data.ncd.PatientVisitResponse
import org.medtroniclabs.uhis.data.offlinesync.model.RequestGetSyncStatus
import org.medtroniclabs.uhis.data.offlinesync.model.ResponseSyncedFollowUps
import org.medtroniclabs.uhis.data.offlinesync.model.ResponseSyncedHouseholds
import org.medtroniclabs.uhis.data.offlinesync.model.ResponseSyncedMembers
import org.medtroniclabs.uhis.data.offlinesync.model.SyncResponse
import org.medtroniclabs.uhis.data.registration.FillMedicineResponse
import org.medtroniclabs.uhis.data.registration.FillPrescriptionListResponse
import org.medtroniclabs.uhis.data.registration.FillPrescriptionRequest
import org.medtroniclabs.uhis.data.registration.FillPrescriptionUpdateRequest
import org.medtroniclabs.uhis.data.registration.InvestigationReq
import org.medtroniclabs.uhis.data.registration.MedicationSearchReqModel
import org.medtroniclabs.uhis.data.registration.NurseCreateResponse
import org.medtroniclabs.uhis.data.registration.NurseMrRequestModel
import org.medtroniclabs.uhis.data.registration.PatientCreateResponse
import org.medtroniclabs.uhis.data.registration.PatientDetailsModel
import org.medtroniclabs.uhis.data.registration.PrescriptionModel
import org.medtroniclabs.uhis.data.registration.PrescriptionRefillHistoryResponse
import org.medtroniclabs.uhis.data.registration.QRCodeRequest
import org.medtroniclabs.uhis.data.registration.QRCodeResponse
import org.medtroniclabs.uhis.data.registration.RequestPatientDetail
import org.medtroniclabs.uhis.data.registration.ResponsePatientDetail
import org.medtroniclabs.uhis.data.registration.SummaryResponse
import org.medtroniclabs.uhis.data.registration.UpdatePrescribedFacilityRequest
import org.medtroniclabs.uhis.data.registration.UserDashboardRequest
import org.medtroniclabs.uhis.data.registration.UserDashboardResponse
import org.medtroniclabs.uhis.data.resource.RequestAllEntities
import org.medtroniclabs.uhis.data.support.SupportDataResponse
import org.medtroniclabs.uhis.data.telesupport.TCPatientDetailsResponse
import org.medtroniclabs.uhis.data.transfer.TransferMemberListItem
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.DivisionEntity
import org.medtroniclabs.uhis.db.entity.MemberAssessmentHistoryEntity
import org.medtroniclabs.uhis.db.entity.VillageEntity
import org.medtroniclabs.uhis.model.CultureLocaleModel
import org.medtroniclabs.uhis.model.LabTestCreateRequest
import org.medtroniclabs.uhis.model.LabTestListRequest
import org.medtroniclabs.uhis.model.LabTestListResponse
import org.medtroniclabs.uhis.model.PatientDetailRequest
import org.medtroniclabs.uhis.model.PatientListRespModel
import org.medtroniclabs.uhis.model.ReferralDetailRequest
import org.medtroniclabs.uhis.model.RemoveLabTestRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("/auth-service/session")
    suspend fun doLogin(
        @Body request: RequestBody,
    ): Response<LoginResponse>

    @POST("/spice-service/static-data/user-data")
    suspend fun getMetaDataInformation(): Response<APIResponse<MetaDataResponse>>

    @GET("/spice-service/static-data/config-version")
    suspend fun getConfigVersion(): Response<APIResponse<Long>>

    @POST("/spice-service/static-data/form-data")
    suspend fun getForms(
        @Body formRequest: FormRequest,
    ): Response<APIResponse<FormResponse>>

    @POST("/spice-service/static-data/meta-data")
    suspend fun getFormMetadata(
        @Body request: FormMetaRequest,
    ): Response<APIResponse<UserSymptomsEntity>>

    @POST("/offline-service/offline-sync/create")
    @JvmSuppressWildcards
    suspend fun postOfflineSyncData(
        @Body map: Map<String, Any>,
    ): Response<SyncResponse>

    @POST("/offline-service/offline-sync/status")
    suspend fun getOfflineSyncStatus(
        @Body request: RequestGetSyncStatus,
    ): Response<SyncResponse>

    /**
     * Downloads households for the user's villages.
     * `lastSyncTime` on the request is this API's stored watermark, or the deprecated combined
     * `SERVER_LAST_SYNCED` value when that watermark is still unset.
     */
    @POST("/offline-service/offline-sync/households")
    suspend fun fetchSyncedHouseholds(
        @Body request: RequestAllEntities,
    ): Response<ResponseSyncedHouseholds>

    /** Downloads household members. Same request shape as [fetchSyncedHouseholds]. */
    @POST("/offline-service/offline-sync/members")
    suspend fun fetchSyncedMembers(
        @Body request: RequestAllEntities,
    ): Response<ResponseSyncedMembers>

    /** Downloads follow-ups and follow-up criteria. Same request shape as [fetchSyncedHouseholds]. */
    @POST("/offline-service/offline-sync/follow-ups")
    suspend fun fetchSyncedFollowUps(
        @Body request: RequestAllEntities,
    ): Response<ResponseSyncedFollowUps>

    @POST("/offline-service/offline-sync/member-assessment-history")
    suspend fun fetchMemberAssessmentHistory(
        @Body request: RequestAllEntities,
    ): Response<List<MemberAssessmentHistoryEntity>>

    @POST("spice-service/patient/patientDetails")
    suspend fun getPatient(
        @Body request: PatientDetailRequest,
    ): Response<APIResponse<PatientListRespModel>>

    @POST("spice-service/prescription-request/list")
    suspend fun getPrescriptionList(
        @Body request: PrescriptionListRequest,
    ): Response<APIResponse<ArrayList<Prescription>>>

    @POST("/spice-service/prescription-request/prescribed-details")
    suspend fun getPrescription(
        @Body request: ReferralDetailRequest,
    ): Response<APIResponse<HistoryEntity>>

    @POST("spice-service/investigation/create")
    suspend fun createLabTest(
        @Body request: LabTestCreateRequest,
    ): Response<APIResponse<Map<String, Any>>>

    @POST("spice-service/investigation/list")
    suspend fun getLabTestList(
        @Body request: LabTestListRequest,
    ): Response<APIResponse<ArrayList<LabTestListResponse>>>

    @POST("/spice-service/investigation/remove")
    suspend fun removeLabTest(
        @Body request: RemoveLabTestRequest,
    ): Response<APIResponse<Map<String, Any>>>

    @POST("/spice-service/investigation/history-list")
    suspend fun getInvestigationHistoryList(
        @Body request: ReferralDetailRequest,
    ): Response<APIResponse<HistoryEntity>>

    @POST("/user-service/user/forgot-password/{email}/{client}")
    suspend fun forgotPassword(
        @Path("email") email: String,
        @Path("client") client: String,
    ): Response<APIResponse<String?>>

    @POST("/user-service/user/verify-token/{token}")
    suspend fun verifyToken(
        @Path("token") token: String,
    ): Response<APIResponse<String?>>

    @POST("/user-service/user/reset-password/{token}")
    suspend fun resetPassword(
        @Path("token") token: String,
        @Body request: RequestChangePassword,
    ): Response<APIResponse<ResponseChangePassword>>

    @POST("spice-service/static-data/app-version")
    suspend fun checkAppVersion(): Response<APIResponse<Boolean>>

    @POST("spice-service/bplog/list")
    suspend fun bpLogList(
        @Body request: BPBGListModel,
    ): Response<APIResponse<BPBGListModel>>

    @POST("spice-service/glucoselog/list")
    suspend fun glucoseLogList(
        @Body request: BPBGListModel,
    ): Response<APIResponse<BPBGListModel>>

    @POST("/spice-service/patientvisit/create")
    suspend fun createPatientVisit(
        @Body request: PatientVisitRequest,
    ): Response<APIResponse<PatientVisitResponse>>

    @POST("/spice-service/medical-review/confirm-diagnosis/update")
    suspend fun createConfirmDiagonsis(
        @Body request: NCDDiagnosisRequestResponse,
    ): Response<APIResponse<HashMap<String, Any>>>

    @POST("/spice-service/prescription-request/fill-prescription/list")
    suspend fun getPrescriptionDispenseList(
        @Body request: DispenseUpdateRequest,
    ): Response<APIResponse<ArrayList<DispensePrescriptionResponse>>>

    @POST("/spice-service/prescription-request/fill-prescription/update")
    suspend fun updateDispensePrescription(
        @Body request: DispensePrescriptionRequest,
    ): Response<APIResponse<DispenseUpdateResponse>>

    @POST("/spice-service/prescription-request/refill-prescription/history")
    suspend fun getDispensePrescriptionHistory(
        @Body request: DispenseUpdateRequest,
    ): Response<APIResponse<ArrayList<DispensePrescriptionResponse>>>

    @POST("/spice-service/patient/update")
    suspend fun ncdUpdatePatientDetail(
        @Body request: HashMap<String, Any>,
    ): Response<APIResponse<HashMap<String, Any>>>

    @POST("/spice-service/devicedetails")
    suspend fun updateDeviceDetails(
        @Body request: DeviceDetails,
    ): Response<APIResponse<DeviceDetails>>

    @POST("/user-service/user/update-culture")
    suspend fun cultureLocaleUpdate(
        @Body request: CultureLocaleModel,
    ): Response<APIResponse<HashMap<String, Any>>>

    @POST("/user-service/user/support")
    suspend fun createSupportRequest(
        @Body request: NCDSupportRequest,
    ): Response<APIResponse<String>>

    /**
     * Uploads the app data bundle to support. [body] is the `multipart/form-data` body with the
     * `request` JSON part and the `file` part; it is passed whole so its one-shot, progress
     * reporting wrapper reaches OkHttp.
     */
    @POST("/user-service/user/support")
    suspend fun sendAppDataToSupport(
        @Body body: RequestBody,
    ): Response<APIResponse<SupportDataResponse>>

    @POST("/spice-service/patient/search")
    suspend fun searchPatientById(
        @Body request: PatientDataModel,
    ): APIResponse<ArrayList<PatientListResModel>>

    @POST("/spice-service/patient/member-details")
    suspend fun getMemberDetails(
        @Body request: RequestMemberDetails,
    ): Response<ResponseBody>

    @POST("/spice-service/patient/followup-list")
    suspend fun patientFollowUpList(
        @Body request: PatientDataModel,
    ): APIResponse<ArrayList<PatientListResModel>>

    /**
     * Tele Support follow-up list from cfr-service, used when
     * [org.medtroniclabs.uhis.data.FeatureFlag.FOLLOW_UP_LIST_V2] is on. Its data is current up to
     * the previous day; calls made today are applied on the device.
     */
    @POST("/cfr-service/patient/followup-list")
    suspend fun patientFollowUpListV2(
        @Body request: PatientDataModel,
    ): APIResponse<ArrayList<PatientListResModel>>

    @POST("/spice-service/patient/list")
    suspend fun patientList(
        @Body request: PatientDataModel,
    ): APIResponse<ArrayList<PatientListResModel>>

    @POST("/spice-service/patient/validate-duplicate-nudge")
    suspend fun validatePatient(
        @Body request: JsonObject,
    ): Response<APIResponse<Boolean>>

    @POST("/spice-service/patient/register")
    suspend fun createPatient(
        @Body request: JsonObject,
    ): Response<APIResponse<PatientCreateResponse>>

    @POST("/spice-service/patient/validate-qr-code")
    suspend fun validateQRCodeValidation(
        @Body qrCodeRequest: QRCodeRequest,
    ): Response<QRCodeResponse>

    @POST("/spice-service/patient/patientDetails")
    suspend fun getPatientDetails(
        @Body request: PatientDetailRequest,
    ): Response<APIResponse<PatientDetailsModel>>

    @POST("/admin-service/medication/search")
    suspend fun searchMedication(
        @Body request: MedicationSearchReqModel,
    ): Response<APIResponse<ArrayList<PrescriptionModel>>>

    @POST("/spice-service/medical-review/summary")
    suspend fun getPatientMedicalReviewSummary(
        @Body request: MedicalReviewBaseRequest,
    ): Response<APIResponse<SummaryResponse>>

    @POST("/spice-service/patient/get-by-id")
    suspend fun getScreeningDetails(
        @Body request: RequestPatientDetail,
    ): Response<APIResponse<ResponsePatientDetail>>

    @POST("/admin-service/medication/recommendation")
    suspend fun medicationList(
        @Body request: MedicationSearchReqModel,
    ): Response<APIResponse<ArrayList<PrescriptionModel>>>

    @POST("/spice-service/medical-review/create")
    suspend fun createNurseMedicalReview(
        @Body request: NurseMrRequestModel,
    ): Response<APIResponse<NurseCreateResponse>>

    @POST("/admin-service/lab-test-customization/recommendation")
    suspend fun getPatientLabTestRecommendation(
        @Body countryId: InvestigationReq,
    ): Response<APIResponse<List<ResLabTestRecommendations>>>

    @POST("/spice-service/patient-labtest/review")
    suspend fun reviewLabTestResult(
        @Body request: HashMap<String, Any>,
    ): Response<APIResponse<HashMap<String, Any>>>

    @PUT("/spice-service/medical-review/update-prescribed-facility")
    suspend fun updatePrescribedFacility(
        @Body request: UpdatePrescribedFacilityRequest,
    ): Response<APIResponse<Boolean>>

    @POST("/spice-service/fill-prescription/update")
    suspend fun fillPrescriptionUpdate(
        @Body request: FillPrescriptionUpdateRequest,
    ): Response<APIResponse<ArrayList<FillMedicineResponse>>>

    @POST("/spice-service/fill-prescription/list")
    suspend fun getPatientFillPrescriptionList(
        @Body request: FillPrescriptionRequest,
    ): Response<APIResponse<ArrayList<FillPrescriptionListResponse>>>

    @POST("/spice-service/prescription/refill-history")
    suspend fun getPrescriptionRefillHistory(
        @Body request: org.medtroniclabs.uhis.data.registration.PatientPrescriptionModel,
    ): Response<APIResponse<ArrayList<PrescriptionRefillHistoryResponse>>>

    @POST("/spice-service/screening/dashboard-count")
    suspend fun getProviderDashboardDetails(
        @Body request: UserDashboardRequest,
    ): Response<APIResponse<UserDashboardResponse>>

    @POST("/spice-service/tele-support/patient-record")
    suspend fun getTCPatientRecord(
        @Body request: PatientDetailsFollowUp,
    ): Response<APIResponse<TCPatientDetailsResponse>>

    @POST("spice-service/call-register")
    suspend fun callRegister(
        @Body request: RegisterCallRequest,
    ): Response<APIResponse<RegisterCallResponse>>

    @GET("spice-service/call-register")
    suspend fun getCallRegister(
        @Query("upazilaId") upazilaId: Long?,
    ): Response<APIResponse<RegisterCallResponse>>

    @PUT("spice-service/call-register")
    suspend fun updateStatusCallRegister(
        @Body request: UpdatePatientCallRegister,
    ): Response<APIResponse<UpdatePatientCallRegister>>

    /**
     * Divisions available for transfer search.
     */
    @GET("/admin-service/regions/divisions")
    suspend fun getDivisions(): Response<APIResponse<ArrayList<DivisionEntity>>>

    /**
     * Districts that belong to [divisionId].
     */
    @GET("/admin-service/regions/districts")
    suspend fun getDistricts(
        @Query("divisionId") divisionId: Long,
    ): Response<APIResponse<ArrayList<DistrictEntity>>>

    /**
     * Upazilas that belong to [districtId]. Same shape as user-data chiefdoms.
     */
    @GET("/admin-service/regions/upazilas")
    suspend fun getUpazilas(
        @Query("districtId") districtId: Long,
    ): Response<APIResponse<ArrayList<ChiefDomEntity>>>

    /**
     * Unions that belong to [upazilaId]. Same shape as user-data villages.
     */
    @GET("/admin-service/regions/unions")
    suspend fun getUnions(
        @Query("upazilaId") upazilaId: Long,
    ): Response<APIResponse<ArrayList<VillageEntity>>>

    /**
     * Villages that belong to [unionId]. Same shape as user-data sub-villages.
     */
    @GET("/admin-service/regions/villages")
    suspend fun getVillages(
        @Query("unionId") unionId: Long,
    ): Response<APIResponse<ArrayList<SubVillage>>>

    /**
     * Members in the selected region who can be transferred.
     * [gender] and [ageRange] are omitted when the search left that filter on Any.
     */
    @GET("/spice-service/member-transfer/member-list")
    suspend fun getTransferMembers(
        @Query("divisionId") divisionId: Long,
        @Query("districtId") districtId: Long,
        @Query("upazilaId") upazilaId: Long,
        @Query("unionId") unionId: Long,
        @Query("villageId") villageId: Long,
        @Query("skip") skip: Int = 0,
        @Query("limit") limit: Int = 20,
        @Query("gender") gender: String? = null,
        @Query("ageRange") ageRange: String? = null,
    ): Response<APIResponse<ArrayList<TransferMemberListItem>>>
}
