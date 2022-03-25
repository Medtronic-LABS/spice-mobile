package com.mdtlabs.ncd.network

import com.google.gson.JsonObject
import com.mdtlabs.ncd.data.assesssment.AssessmentPatientResponse
import com.mdtlabs.ncd.data.assesssment.BPLogModel
import com.mdtlabs.ncd.data.assesssment.SearchRequest
import com.mdtlabs.ncd.data.enrollment.PatientModel
import com.mdtlabs.ncd.data.model.*
import com.mdtlabs.ncd.formgeneration.model.FormResponseRootModel
import retrofit2.Response

interface ApiHelper {
    suspend fun getCulture(): Response<CultureModel>
    suspend fun getTranslation(): Response<HashMap<*, *>>
    suspend fun doLogin(loginRequest: LoginRequest): Response<LoginResponse>
    suspend fun getDynamicFormsRemote(workFlow: String): Response<FormResponseRootModel>
    suspend fun resetPassword(forgotPasswordRequest: ForgotPasswordRequest): Response<ForgotPasswordResponse>
    suspend fun getMetaData(): Response<MetaDataResponse>
    suspend fun getLabFactor(): Response<RiskFactorResponse>
    suspend fun getPatients(): Response<ArrayList<PatientModel>>
    suspend fun createPatientScreening(createRequest: JsonObject): Response<ScreeningPatientResponse>
    suspend fun getScreeningDetails(request: ScreeningRequestModel): Response<SearchResponse>
    suspend fun createPatient(request: JsonObject): Response<PatientCreateResponse>
    suspend fun userLogout(): Response<LogoutResponse>
    suspend fun searchPatient(request: SearchRequest): Response<SearchResponse>
    suspend fun createPatientAssessment(createRequest: JsonObject): Response<AssessmentPatientResponse>
    suspend fun getPatientDetails(request: PatientDetailsModel): Response<PatientDetailsModel>
    suspend fun patientsList(patientsListReqModel: PatientListReqModel): PatientListRespModel
    suspend fun getMedicalReviewStaticData(): Response<MedicalReviewStaticResponse>
    suspend fun getPatientBPLogList(request: AssessmentListRequest): Response<BPLogListResponse>
    suspend fun createPatientBPLog(createRequest: JsonObject): Response<BPLogModel>
    suspend fun createFirstMedicalReview(request: initialEncounterRequest): Response<initialEncounterResponse>
    suspend fun createContinuousMedicalReview(request: CreateContinuousMedicalRequest): Response<initialEncounterResponse>
    suspend fun getPatientBloodGlucoseList(request: AssessmentListRequest): Response<BloodGlucoseListResponse>
    suspend fun createBloodGlucoseBPLog(createRequest: JsonObject): Response<BPLogModel>
    suspend fun createMentalHealth(request: HashMap<String, Any>): Response<HashMap<String, Any>>
    suspend fun searchLabTest(request: SearchModel): Response<ArrayList<LabTestSearchResponse>>
    suspend fun getLabTestResult(request: HashMap<String, String>): Response<ArrayList<HashMap<String, Any>>>
    suspend fun getPatientLabTestHistory(request: PatientHistoryRequest): Response<PatientLabTestHistoryResponse>
    suspend fun searchMedication(medicationSearchReqModel: MedicationSearchReqModel): Response<MedicationSearchRespModel>
    suspend fun createPregnancy(request: PregnancyCreateRequest): Response<HashMap<String, Any>>
    suspend fun getPatientMedicalReviewHistoryList(request: PatientHistoryRequest): Response<PatientMedicalReviewHistoryResponse>
    suspend fun getPatientPrescriptionHistoryList(request: PatientHistoryRequest): Response<PatientPrescriptionHistoryResponse>
    suspend fun confirmDiagnosis(request: ConfirmDiagnosesRequest): Response<HashMap<String, Any>>
    suspend fun getPatientLifeStyleDetails(requestPatient: PatientLifeStyleRequest): Response<PatientLifeStyleResponse>
    suspend fun createPatientVisit(request: MedicalReviewBaseRequest): Response<PatientVisit>
}