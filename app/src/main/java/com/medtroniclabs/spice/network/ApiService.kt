package com.medtroniclabs.spice.network

import com.google.gson.JsonObject
import com.medtroniclabs.spice.data.assesssment.AssessmentPatientResponse
import com.medtroniclabs.spice.data.assesssment.BPLogModel
import com.medtroniclabs.spice.data.assesssment.SearchRequest
import com.medtroniclabs.spice.data.enrollment.PatientModel
import com.medtroniclabs.spice.data.model.*
import com.medtroniclabs.spice.data.ui.PatientBasicRequest
import com.medtroniclabs.spice.formgeneration.model.FormResponseRootModel
import com.medtroniclabs.spice.network.resource.APIResponse
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface ApiService {

    @POST("/auth-service/session")
    suspend fun doLogin(@Body request: RequestBody): Response<LoginResponse>

    @GET("/spice-service/static-data")
    suspend fun getMetaData(): Response<APIResponse<MetaDataResponse>>

    @GET("/spice-service/static-data/medical-review")
    suspend fun getMedicalReviewStaticData(): Response<APIResponse<MedicalReviewStaticResponse>>

    @POST("/spice-service/patient/search")
    suspend fun searchPatientById(@Body request: PatientsDataModel): APIResponse<ArrayList<PatientListRespModel>>

    @POST("/spice-service/patient/advance-search/country")
    suspend fun advancedSearchCountry(@Body request: PatientsDataModel): APIResponse<ArrayList<PatientListRespModel>>

    @POST("/spice-service/patient/advance-search/site")
    suspend fun advancedSearchSite(@Body request: PatientsDataModel): APIResponse<ArrayList<PatientListRespModel>>

    @POST("/spice-service/patient/list")
    suspend fun patientList(@Body request: PatientsDataModel): APIResponse<ArrayList<PatientListRespModel>>

    @POST("/spice-service/patientvisit")
    suspend fun createPatientVisit(@Body request: MedicalReviewBaseRequest): Response<APIResponse<PatientVisit>>

    @POST("/spice-service/${NetworkConstants.DEVICE_DETAILS}")
    suspend fun saveDeviceDetails(
        @Header("TenantId") tenantId: Long,
        @Body deviceInfo: DeviceInfo
    ): Response<APIResponse<DeviceInfo>>

    @POST("/spice-service/patient/details")
    suspend fun getPatientDetails(@Body request: PatientDetailsModel): Response<APIResponse<PatientDetailsModel>>

    @POST("/spice-service/screeninglog/details")
    suspend fun getScreeningDetails(@Body request: ScreeningDetail): Response<HashMap<String, Any>>

    @POST("/auth-service/logout")
    suspend fun userLogout(): Response<ResponseBody>

    @POST("/spice-service/medical-review")
    suspend fun createContinuousMedicalReview(@Body request: MedicalReviewEditModel): Response<APIResponse<InitialEncounterResponse>>

    @POST("/spice-service/medical-review/summary")
    suspend fun getPatientMedicalReviewSummary(@Body request: MedicalReviewBaseRequest): Response<APIResponse<SummaryResponse>>

    @POST("/spice-service/patient/enrollment")
    suspend fun createPatient(@Body request: JsonObject): Response<APIResponse<PatientCreateResponse>>

    @GET("/user-service/user/validate")
    suspend fun validateSession(): Response<ResponseBody>

    @POST("spice-service/medical-review/count")
    suspend fun getBadgeCount(@Body request: BadgeModel): Response<APIResponse<BadgeResponseModel>>

    @PUT("/spice-service/patient-treatment-plan/update")
    suspend fun updateTreatmentPlan(@Body request: HashMap<String, Any>): Response<HashMap<String, Any>>

    @POST("/spice-service/patient-treatment-plan/details")
    suspend fun treatmentPlanDetails(@Body request: HashMap<String, Any>): Response<APIResponse<HashMap<String, Any>>>

    @POST("/spice-service/screeninglog")
    suspend fun createScreeningLog(@Body createRequest: JsonObject): Response<ScreeningPatientResponse>

    @POST("/spice-service/bplog/list")
    suspend fun getPatientBPLogList(@Body request: AssessmentListRequest): Response<APIResponse<BPLogListResponse>>

    @POST("/spice-service/bplog")
    suspend fun createPatientBPLog(@Body createRequest: JsonObject): Response<APIResponse<BPLogModel>>

    @POST("/spice-service/glucoselog/list")
    suspend fun getPatientBloodGlucoseList(@Body request: AssessmentListRequest): Response<APIResponse<BloodGlucoseListResponse>>

    @POST("/spice-service/glucoselog")
    suspend fun createBloodGlucoseBPLog(@Body request: JsonObject): Response<BPLogModel>

    @POST("/spice-service/assessment/bplog-create")
    suspend fun createBpLog(@Body request: HashMap<String, Any>): Response<HashMap<String, Any>>

    @POST("/spice-service/assessment/glucoselog-create")
    suspend fun createGlucoseLog(@Body request: HashMap<String, Any>): Response<HashMap<String, Any>>

    @PUT("/spice-service/patient/update")
    suspend fun updatePatient(@Body request: HashMap<String, Any>): Response<APIResponse<HashMap<String, Any>>>

    @GET("/culture")
    suspend fun getCulture(): Response<CultureModel>

    @GET("/translation")
    suspend fun getTranslations(): Response<HashMap<*, *>>

    @GET("/{workflow}")
    suspend fun getDynamicForms(@Path("workflow") workFlow: String): Response<FormResponseRootModel>

    @POST("/user/forgot-password")
    suspend fun resetPassword(@Body forgotPasswordRequest: ForgotPasswordRequest): Response<ForgotPasswordResponse>

    @GET("/riskAlgorithm")
    suspend fun getLabFactor(): Response<RiskFactorResponse>

    @GET("/get-patients")
    suspend fun getPatients(): Response<ArrayList<PatientModel>>

    @POST("/screening/create")
    suspend fun createPatientScreening(@Body createRequest: JsonObject): Response<ScreeningPatientResponse>

    @POST("/screening/search")
    suspend fun getScreeningDetails(@Body request: ScreeningRequestModel): Response<SearchResponse>

    @POST("/patient/search")
    suspend fun searchPatient(@Body request: SearchRequest): Response<PatientDetailsModel>

    @POST("/spice-service/assessment")
    suspend fun createPatientAssessment(@Body createRequest: JsonObject): Response<APIResponse<AssessmentPatientResponse>>

    @POST("/patient/mental-health/create")
    suspend fun createMentalHealth(@Body request: HashMap<String, Any>): Response<HashMap<String, Any>>

    @POST("/spice-service/patient-labtest/search")
    suspend fun searchLabTest(@Body request: SearchModel): Response<APIResponse<ArrayList<LabTestSearchResponse>>>

    @POST("/labtest-result/list")
    suspend fun getLabTestResult(@Body request: HashMap<String, Long>): Response<ArrayList<HashMap<String, Any>>>

    @POST("/patient-labtest/list")
    suspend fun getPatientLabTestHistory(@Body request: PatientHistoryRequest): Response<PatientLabTestHistoryResponse>

    @POST("/medication/search")
    suspend fun searchMedication(@Body request: MedicationSearchReqModel): Response<APIResponse<ArrayList<PrescriptionModel>>>

    @POST("/spice-service/patient/pregnancy-details/create")
    suspend fun createPregnancy(@Body request: PregnancyCreateRequest): Response<APIResponse<HashMap<String, Any>>>

    @POST("/spice-service/patient/pregnancy-details/update")
    suspend fun updatePregnancy(@Body request: PregnancyCreateRequest): Response<APIResponse<HashMap<String, Any>>>

    @POST("/spice-service/patient/pregnancy-details")
    suspend fun getPatientPregnancyDetails(@Body request: PatientPregnancyModel): Response<APIResponse<PregnancyCreateRequest>>

    @PATCH("/spice-service/patient/confirm-diagnosis/update")
    suspend fun confirmDiagnosis(@Body request: ConfirmDiagnosesRequest): Response<HashMap<String, Any>>

    @POST("/spice-service/medical-review/list")
    suspend fun getPatientMedicalReviewHistoryList(@Body request: MedicalReviewBaseRequest): Response<APIResponse<PatientMedicalReviewHistoryResponse>>

    @POST("/prescription-history/list")
    suspend fun getPatientPrescriptionHistoryList(@Body request: PatientHistoryRequest): Response<PatientPrescriptionHistoryResponse>

    @POST("/patient/lifestyle/details")
    suspend fun getPatientLifeStyleDetails(@Body requestPatient: PatientLifeStyleRequest): Response<ArrayList<PatientLifeStyle>>

    @POST("/medical-review/update")
    suspend fun postMedicalReviewSignature(
        @Header("Authorization") token: String,
        @Body body: RequestBody
    ): Response<Map<String, Any>>

    @POST("/update-tenant")
    suspend fun switchOrganization(@Body request: SwitchOrganizationRequest): Response<Map<String, Any>>

    @POST("/mental-health/details")
    suspend fun getMentalHealthDetails(@Body request: HashMap<String, Any>): Response<HashMap<String, Any>>

    @POST("/patient/mental-health/update")
    suspend fun updateMentalHealth(@Body request: HashMap<String, Any>): Response<HashMap<String, Any>>

    @POST("/prescription/create")
    suspend fun createPrescription(
        @Header("Authorization") token: String,
        @Body body: RequestBody
    ): Response<ResponseDataModel>

    @POST("/prescription/update")
    suspend fun updatePrescription(
        @Header("Authorization") token: String,
        @Body body: RequestBody
    ): Response<ResponseDataModel>

    @POST("/prescription/list")
    suspend fun getPrescriptionList(@Body request: PatientPrescriptionModel): Response<ArrayList<PrescriptionModel>>

    @POST("/prescription/remove")
    suspend fun removePrescription(@Body request: PatientPrescriptionModel): Response<ResponseDataModel>

    @POST("fill-prescription/list")
    suspend fun getPatientFillPrescriptionList(@Body request: FillPrescriptionRequest): Response<ArrayList<FillPrescriptionListResponse>>

    @POST("fill-prescription/update")
    suspend fun fillPrescriptionUpdate(@Body request: FillPrescriptionUpdateRequest): Response<HashMap<String, Any>>

    @POST("/patient-labtest/list")
    suspend fun getPatientLabTests(@Body request: HashMap<String, Any?>): Response<LabTestListResponse>

    @POST("/spice-service/patient-labtest")
    suspend fun referLabTest(@Body request: HashMap<String, Any>): Response<HashMap<String, Any>>

    @POST("/patient-labtest-result/create")
    suspend fun createLabTestResult(@Body request: HashMap<String, Any>): Response<HashMap<String, Any>>

    @POST("/patient-labtest-result/details")
    suspend fun getLabTestResultDetails(@Body request: HashMap<String, Any>): Response<HashMap<String, Any>>

    @POST("/patient-labtest/remove")
    suspend fun removeLabTest(@Body request: HashMap<String, Any>): Response<HashMap<String, Any>>

    @POST("/patient-labtest/review")
    suspend fun reviewLabTestResult(@Body request: HashMap<String, Any>): Response<HashMap<String, Any>>

    @POST("/spice-service/patient-lifestyle")
    suspend fun createPatientLifestyle(@Body request: LifeStyleManagement): Response<APIResponse<HashMap<String, Any>>>

    @POST("/patient-lifestyle/update")
    suspend fun updatePatientLifestyle(@Body request: PatientLifestyleModel): Response<LifeStyleManagement>

    @POST("/patient-lifestyle/list")
    suspend fun getPatientLifestyleList(@Body request: PatientLifestyleModel): Response<ArrayList<LifeStyleManagement>>

    @POST("/patient-lifestyle/remove")
    suspend fun removePatientLifestyle(@Body request: PatientLifestyleModel): Response<HashMap<String, Any>>

    @POST("/prescription/refill-history")
    suspend fun getPrescriptionRefillHistory(@Body request: PatientPrescriptionModel): Response<ArrayList<PrescriptionRefillHistoryResponse>>

    @POST("/patient-lifestyle/update-view-status")
    suspend fun clearBadgeNotification(@Body request: PatientLifestyleModel): Response<ResponseDataModel>

    @POST("/spice-service/patient/basic-details")
    suspend fun getPatientBasicDetailEdit(@Body request:PatientBasicRequest):Response<HashMap<String,Any>>

}
