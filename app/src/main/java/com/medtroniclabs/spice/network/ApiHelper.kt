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
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body

interface ApiHelper {
    suspend fun getCulture(): Response<CultureModel>
    suspend fun getTranslation(): Response<HashMap<*, *>>
    suspend fun doLogin(loginRequest: MultipartBody): Response<LoginResponse>
    suspend fun getDynamicFormsRemote(workFlow: String): Response<FormResponseRootModel>
    suspend fun resetPassword(forgotPasswordRequest: ForgotPasswordRequest): Response<ForgotPasswordResponse>
    suspend fun getMetaData(): Response<APIResponse<MetaDataResponse>>
    suspend fun saveDeviceDetails(tenantId: Long, deviceInfo: DeviceInfo): Response<APIResponse<DeviceInfo>>
    suspend fun getLabFactor(): Response<RiskFactorResponse>
    suspend fun getPatients(): Response<ArrayList<PatientModel>>
    suspend fun createPatientScreening(createRequest: JsonObject): Response<ScreeningPatientResponse>
    suspend fun getScreeningDetails(request: ScreeningRequestModel): Response<SearchResponse>
    suspend fun createPatient(request: JsonObject): Response<APIResponse<PatientCreateResponse>>
    suspend fun userLogout(): Response<ResponseBody>
    suspend fun searchPatient(request: SearchRequest): Response<PatientDetailsModel>
    suspend fun createPatientAssessment(createRequest: JsonObject): Response<APIResponse<AssessmentPatientResponse>>
    suspend fun getPatientDetails(request: PatientDetailsModel): Response<APIResponse<PatientDetailsModel>>
    suspend fun getMedicalReviewStaticData(): Response<APIResponse<MedicalReviewStaticResponse>>
    suspend fun getPatientBPLogList(request: AssessmentListRequest): Response<APIResponse<BPLogListResponse>>
    suspend fun createPatientBPLog(createRequest: JsonObject): Response<APIResponse<BPLogModel>>
    suspend fun createContinuousMedicalReview(request: MedicalReviewEditModel): Response<APIResponse<InitialEncounterResponse>>
    suspend fun getPatientBloodGlucoseList(request: AssessmentListRequest): Response<APIResponse<BloodGlucoseListResponse>>
    suspend fun createBloodGlucoseBPLog(createRequest: JsonObject): Response<BPLogModel>
    suspend fun createMentalHealth(request: HashMap<String, Any>): Response<HashMap<String, Any>>
    suspend fun searchLabTest(request: SearchModel): Response<APIResponse<ArrayList<LabTestSearchResponse>>>
    suspend fun getLabTestResult(request: HashMap<String, Long>): Response<ArrayList<HashMap<String, Any>>>
    suspend fun getPatientLabTestHistory(request: PatientHistoryRequest): Response<PatientLabTestHistoryResponse>
    suspend fun createPregnancy(request: PregnancyCreateRequest): Response<APIResponse<HashMap<String, Any>>>
    suspend fun updatePregnancy(request: PregnancyCreateRequest): Response<APIResponse<HashMap<String, Any>>>
    suspend fun getPatientPregnancyDetails(request: PatientPregnancyModel): Response<APIResponse<PregnancyCreateRequest>>
    suspend fun getPatientMedicalReviewHistoryList(request: MedicalReviewBaseRequest): Response<APIResponse<PatientMedicalReviewHistoryResponse>>
    suspend fun getPatientPrescriptionHistoryList(request: PatientHistoryRequest): Response<PatientPrescriptionHistoryResponse>
    suspend fun confirmDiagnosis(request: ConfirmDiagnosesRequest): Response<HashMap<String, Any>>
    suspend fun getPatientLifeStyleDetails(requestPatient: PatientLifeStyleRequest): Response<ArrayList<PatientLifeStyle>>
    suspend fun createPatientVisit(request: MedicalReviewBaseRequest): Response<APIResponse<PatientVisit>>
    suspend fun getPatientMedicalReviewSummary(request: MedicalReviewBaseRequest): Response<APIResponse<SummaryResponse>>
    suspend fun postMedicalReviewSignature(
        token: String,
        body: RequestBody
    ): Response<Map<String, Any>>

    suspend fun switchOrganization(@Body request: SwitchOrganizationRequest): Response<Map<String, Any>>
    suspend fun getMentalHealthDetails(request: HashMap<String, Any>): Response<HashMap<String, Any>>
    suspend fun updateMentalHealth(request: HashMap<String, Any>): Response<HashMap<String, Any>>
    suspend fun getPatientFillPrescriptionList(request: FillPrescriptionRequest): Response<ArrayList<FillPrescriptionListResponse>>
    suspend fun fillPrescriptionUpdate(request: FillPrescriptionUpdateRequest): Response<HashMap<String, Any>>
    suspend fun searchMedication(request: MedicationSearchReqModel): Response<APIResponse<kotlin.collections.ArrayList<PrescriptionModel>>>
    suspend fun createPrescription(
        token: String,
        body: RequestBody
    ): Response<ResponseDataModel>
    suspend fun updatePrescription(
        token: String,
        body: RequestBody
    ): Response<ResponseDataModel>
    suspend fun getPrescriptionList(request: PatientPrescriptionModel): Response<ArrayList<PrescriptionModel>>
    suspend fun removePrescription(request: PatientPrescriptionModel): Response<ResponseDataModel>
    suspend fun updateTreatmentPlan(@Body request: HashMap<String, Any>): Response<HashMap<String, Any>>
    suspend fun treatmentPlanDetails(@Body request: HashMap<String, Any>): Response<APIResponse<HashMap<String, Any>>>
    suspend fun searchPatientById(request: PatientsDataModel): APIResponse<ArrayList<PatientListRespModel>>
    suspend fun advancedSearchCountry(request: PatientsDataModel): APIResponse<ArrayList<PatientListRespModel>>
    suspend fun advancedSearchSite(request: PatientsDataModel): APIResponse<ArrayList<PatientListRespModel>>
    suspend fun patientsList(request: PatientsDataModel): APIResponse<ArrayList<PatientListRespModel>>
    suspend fun getPatientLabTests(request: HashMap<String, Any?>): Response<LabTestListResponse>
    suspend fun referLabTest(request: HashMap<String, Any>): Response<HashMap<String, Any>>
    suspend fun createLabTestResult(request: HashMap<String, Any>): Response<HashMap<String, Any>>
    suspend fun getLabTestResultDetails(request: HashMap<String, Any>): Response<HashMap<String, Any>>
    suspend fun getBadgeCount(request: BadgeModel): Response<APIResponse<BadgeResponseModel>>
    suspend fun validateSession(): Response<ResponseBody>
    suspend fun removeLabTest(request: HashMap<String, Any>): Response<HashMap<String, Any>>
    suspend fun reviewLabTestResult(request: HashMap<String, Any>): Response<HashMap<String, Any>>
    suspend fun getScreeningDetails(request: ScreeningDetail): Response<HashMap<String, Any>>
    suspend fun createPatientLifestyle(request: LifeStyleManagement): Response<APIResponse<HashMap<String, Any>>>
    suspend fun updatePatientLifestyle(request: PatientLifestyleModel): Response<LifeStyleManagement>
    suspend fun getPatientLifestyleList(request: PatientLifestyleModel): Response<ArrayList<LifeStyleManagement>>
    suspend fun removePatientLifestyle(request: PatientLifestyleModel): Response<HashMap<String, Any>>
    suspend fun getPrescriptionRefillHistory(request: PatientPrescriptionModel): Response<ArrayList<PrescriptionRefillHistoryResponse>>
    suspend fun clearBadgeNotification(request: PatientLifestyleModel): Response<ResponseDataModel>
    suspend fun getPatientBasicDetail(request:PatientBasicRequest): Response<HashMap<String,Any>>
    suspend fun updatePatient(request: HashMap<String, Any>): Response<APIResponse<HashMap<String, Any>>>
    suspend fun createBpLog(request: HashMap<String, Any>) : Response<HashMap<String,Any>>
    suspend fun createGlucoseLog(request: HashMap<String, Any>) : Response<HashMap<String,Any>>
    suspend fun createScreeningLog(createRequest: JsonObject): Response<ScreeningPatientResponse>
}