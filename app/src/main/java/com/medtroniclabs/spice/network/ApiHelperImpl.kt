package com.medtroniclabs.spice.network

import com.google.gson.JsonObject
import com.medtroniclabs.spice.data.assesssment.AssessmentPatientResponse
import com.medtroniclabs.spice.data.assesssment.BPLogModel
import com.medtroniclabs.spice.data.assesssment.SearchRequest
import com.medtroniclabs.spice.data.enrollment.PatientModel
import com.medtroniclabs.spice.data.model.*
import com.medtroniclabs.spice.data.ui.PatientBasicRequest
import com.medtroniclabs.spice.formgeneration.model.FormResponseRootModel
import okhttp3.MultipartBody
import com.medtroniclabs.spice.network.resource.APIResponse
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import javax.inject.Inject

class ApiHelperImpl
@Inject
constructor(private val apiService: ApiService) : ApiHelper {
    override suspend fun getCulture(): Response<CultureModel> {
        return apiService.getCulture()
    }

    override suspend fun getTranslation(): Response<HashMap<*, *>> {
        return apiService.getTranslations()
    }

    override suspend fun doLogin(loginRequest: MultipartBody): Response<LoginResponse> {
        return apiService.doLogin(loginRequest)
    }

    override suspend fun getDynamicFormsRemote(workFlow: String): Response<FormResponseRootModel> =
        apiService.getDynamicForms(workFlow)

    override suspend fun resetPassword(forgotPasswordRequest: ForgotPasswordRequest): Response<ForgotPasswordResponse> {
        return apiService.resetPassword(forgotPasswordRequest)
    }

    override suspend fun getLabFactor(): Response<RiskFactorResponse> {
        return apiService.getLabFactor()
    }

    override suspend fun createPatientScreening(createRequest: JsonObject): Response<ScreeningPatientResponse> {
        return apiService.createPatientScreening(createRequest)
    }

    override suspend fun getScreeningDetails(request: ScreeningRequestModel): Response<SearchResponse> {
        return apiService.getScreeningDetails(request)
    }

    override suspend fun createPatient(request: JsonObject): Response<PatientCreateResponse> {
        return apiService.createPatient(request)
    }

    override suspend fun userLogout(): Response<LogoutResponse> {
        return apiService.userLogout()
    }

    override suspend fun searchPatient(request: SearchRequest): Response<PatientDetailsModel> {
        return apiService.searchPatient(request)
    }

    override suspend fun createPatientAssessment(createRequest: JsonObject): Response<AssessmentPatientResponse> {
        return apiService.createPatientAssessment(createRequest)
    }

    override suspend fun getMetaData(): Response<APIResponse<MetaDataResponse>> {
        return apiService.getMetaData()
    }

    override suspend fun saveDeviceDetails(deviceInfo: DeviceInfo): Response<APIResponse<DeviceInfo>> {
        return apiService.saveDeviceDetails(deviceInfo)
    }

    override suspend fun getPatients(): Response<ArrayList<PatientModel>> {
        return apiService.getPatients()
    }

    override suspend fun getPatientDetails(request: PatientDetailsModel): Response<APIResponse<PatientDetailsModel>> =
        apiService.getPatientDetails(request)

    override suspend fun getMedicalReviewStaticData(): Response<APIResponse<MedicalReviewStaticResponse>> {
        return apiService.getMedicalReviewStaticData()
    }

    override suspend fun createFirstMedicalReview(request: InitialEncounterRequest): Response<InitialEncounterResponse> {
        return apiService.createFirstMedicalReview(request)
    }

    override suspend fun createContinuousMedicalReview(request: MedicalReviewEditModel): Response<InitialEncounterResponse> {
        return apiService.createContinuousMedicalReview(request)
    }

    override suspend fun getPatientBPLogList(request: AssessmentListRequest,): Response<BPLogListResponse> =
        apiService.getPatientBPLogList(request)

    override suspend fun createPatientBPLog(createRequest: JsonObject): Response<BPLogModel> {
        return apiService.createPatientBPLog(createRequest)
    }

    override suspend fun getPatientBloodGlucoseList(request: AssessmentListRequest): Response<BloodGlucoseListResponse> {
        return apiService.getPatientBloodGlucoseList(request)
    }

    override suspend fun createBloodGlucoseBPLog(createRequest: JsonObject): Response<BPLogModel> {
        return apiService.createBloodGlucoseBPLog(createRequest)
    }

    override suspend fun createMentalHealth(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.createMentalHealth(request)
    }

    override suspend fun searchLabTest(request: SearchModel): Response<ArrayList<LabTestSearchResponse>> {
        return apiService.searchLabTest(request)
    }

    override suspend fun getLabTestResult(request: HashMap<String, String>): Response<ArrayList<HashMap<String, Any>>> {
        return apiService.getLabTestResult(request)
    }

    override suspend fun getPatientLabTestHistory(request: PatientHistoryRequest): Response<PatientLabTestHistoryResponse> {
        return apiService.getPatientLabTestHistory(request)
    }

    override suspend fun searchMedication(request: MedicationSearchReqModel): Response<ArrayList<PrescriptionModel>> {
        return apiService.searchMedication(request)
    }

    override suspend fun createPregnancy(request: PregnancyCreateRequest): Response<HashMap<String, Any>> {
        return apiService.createPregnancy(request)
    }

    override suspend fun updatePregnancy(request: PregnancyCreateRequest): Response<HashMap<String, Any>> {
        return apiService.updatePregnancy(request)
    }

    override suspend fun getPatientPregnancyDetails(request: PatientPregnancyModel): Response<PregnancyCreateRequest> {
        return apiService.getPatientPregnancyDetails(request)
    }

    override suspend fun getPatientMedicalReviewHistoryList(request: MedicalReviewBaseRequest): Response<PatientMedicalReviewHistoryResponse> {
        return apiService.getPatientMedicalReviewHistoryList(request)
    }

    override suspend fun getPatientPrescriptionHistoryList(request: PatientHistoryRequest): Response<PatientPrescriptionHistoryResponse> {
        return apiService.getPatientPrescriptionHistoryList(request)
    }

    override suspend fun confirmDiagnosis(request: ConfirmDiagnosesRequest): Response<HashMap<String, Any>> {
        return apiService.confirmDiagnosis(request)
    }

    override suspend fun getPatientLifeStyleDetails(requestPatient: PatientLifeStyleRequest): Response<ArrayList<PatientLifeStyle>> {
        return apiService.getPatientLifeStyleDetails(requestPatient)
    }


    override suspend fun createPatientVisit(request: MedicalReviewBaseRequest): Response<APIResponse<PatientVisit>> {
        return apiService.createPatientVisit(request)
    }

    override suspend fun getPatientMedicalReviewSummary(request: MedicalReviewBaseRequest): Response<SummaryResponse> {
        return apiService.getPatientMedicalReviewSummary(request)
    }

    override suspend fun postMedicalReviewSignature(
        token: String,
        body: RequestBody
    ): Response<Map<String, Any>> {
        return apiService.postMedicalReviewSignature(token, body)
    }

    override suspend fun switchOrganization(request: SwitchOrganizationRequest): Response<Map<String, Any>> {
        return apiService.switchOrganization(request)
    }

    override suspend fun getMentalHealthDetails(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.getMentalHealthDetails(request)
    }

    override suspend fun updateMentalHealth(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.updateMentalHealth(request)
    }

    override suspend fun createPrescription(
        token: String,
        body: RequestBody
    ): Response<ResponseDataModel> {
        return apiService.createPrescription(token, body)
    }

    override suspend fun updatePrescription(
        token: String,
        body: RequestBody
    ): Response<ResponseDataModel> {
        return apiService.updatePrescription(token, body)
    }

    override suspend fun getPrescriptionList(request: PatientPrescriptionModel): Response<ArrayList<PrescriptionModel>> {
        return apiService.getPrescriptionList(request)
    }

    override suspend fun removePrescription(request: PatientPrescriptionModel): Response<ResponseDataModel> {
        return apiService.removePrescription(request)
    }

    override suspend fun getPatientFillPrescriptionList(request: FillPrescriptionRequest): Response<ArrayList<FillPrescriptionListResponse>> {
        return apiService.getPatientFillPrescriptionList(request)
    }

    override suspend fun fillPrescriptionUpdate(request: FillPrescriptionUpdateRequest): Response<HashMap<String, Any>> {
        return apiService.fillPrescriptionUpdate(request)
    }

    override suspend fun updateTreatmentPlan(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.updateTreatmentPlan(request)
    }

    override suspend fun treatmentPlanDetails(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.treatmentPlanDetails(request)
    }

    override suspend fun searchPatientById(request: PatientsDataModel): APIResponse<ArrayList<PatientListRespModel>> {
        return apiService.searchPatientById(request)
    }

    override suspend fun advancedSearchCountry(request: PatientsDataModel): APIResponse<ArrayList<PatientListRespModel>> {
        return apiService.advancedSearchCountry(request)
    }

    override suspend fun advancedSearchSite(request: PatientsDataModel): APIResponse<ArrayList<PatientListRespModel>> {
        return apiService.advancedSearchSite(request)
    }

    override suspend fun patientsList(request: PatientsDataModel): APIResponse<ArrayList<PatientListRespModel>> {
        return apiService.patientList(request)
    }

    override suspend fun getPatientLabTests(request: HashMap<String, Any?>): Response<LabTestListResponse> {
        return apiService.getPatientLabTests(request)
    }

    override suspend fun referLabTest(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.referLabTest(request)
    }

    override suspend fun createLabTestResult(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.createLabTestResult(request)
    }
    override suspend fun getLabTestResultDetails(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.getLabTestResultDetails(request)
    }

    override suspend fun getBadgeCount(request: BadgeModel): Response<APIResponse<BadgeResponseModel>> {
        return apiService.getBadgeCount(request)
    }

    override suspend fun removeLabTest(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.removeLabTest(request)
    }

    override suspend fun reviewLabTestResult(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.reviewLabTestResult(request)
    }

    override suspend fun createPatientLifestyle(request: LifeStyleManagement): Response<HashMap<String, Any>> {
        return apiService.createPatientLifestyle(request)
    }

    override suspend fun removePatientLifestyle(request: PatientLifestyleModel): Response<HashMap<String, Any>> {
        return apiService.removePatientLifestyle(request)
    }

    override suspend fun getScreeningDetails(request: ScreeningDetail): Response<HashMap<String, Any>> {
        return apiService.getScreeningDetails(request)
    }

    override suspend fun validateSession(): Response<ResponseBody> {
        return apiService.validateSession()
    }

    override suspend fun updatePatientLifestyle(request: PatientLifestyleModel): Response<LifeStyleManagement> {
        return apiService.updatePatientLifestyle(request)
    }

    override suspend fun getPatientLifestyleList(request: PatientLifestyleModel): Response<ArrayList<LifeStyleManagement>> {
        return apiService.getPatientLifestyleList(request)
    }

    override suspend fun getPrescriptionRefillHistory(request: PatientPrescriptionModel): Response<ArrayList<PrescriptionRefillHistoryResponse>> {
        return apiService.getPrescriptionRefillHistory(request)
    }

    override suspend fun clearBadgeNotification(request: PatientLifestyleModel): Response<ResponseDataModel> {
        return apiService.clearBadgeNotification(request)
    }

    override suspend fun getPatientBasicDetail(request: PatientBasicRequest): Response<HashMap<String, Any>> {
        return apiService.getPatientBasicDetailEdit(request)
    }

    override suspend fun updatePatient(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.updatePatient(request)
    }

    override suspend fun createBPvitals(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.createBPvitals(request)
    }

    override suspend fun createBloodGlucose(request: HashMap<String, Any>): Response<HashMap<String, Any>> {
        return apiService.createBloodGlucose(request)
    }

    override suspend fun createScreeningLog(createRequest: JsonObject): Response<ScreeningPatientResponse> {
        return apiService.createScreeningLog(createRequest)
    }
}