package org.medtroniclabs.uhis.network

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import org.medtroniclabs.uhis.common.CommonUtils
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
import javax.inject.Inject

class ApiHelperImpl @Inject constructor(
    private val apiService: ApiService,
    @ApplicationContext private val context: Context,
) : ApiHelper {
    override suspend fun doLogin(loginRequest: MultipartBody): Response<LoginResponse> = apiService.doLogin(loginRequest)

    override suspend fun getMetaDataInformation(): Response<APIResponse<MetaDataResponse>> {
        // Mock data - return JSON from assets

/*        val jsonString = CommonUtils.getStringFromAssets("mock_static_data.json", context.assets)
        val type: Type = object : TypeToken<APIResponse<MetaDataResponse>>() {}.type
        val mockResponse: APIResponse<MetaDataResponse> = Gson().fromJson(jsonString, type)
        return Response.success(mockResponse)*/

        // Uncomment below line when backend is ready to use actual API
        return apiService.getMetaDataInformation()
    }

    override suspend fun getForms(formRequest: FormRequest): Response<APIResponse<FormResponse>> = apiService.getForms(formRequest)

    override suspend fun getFormMetadata(request: FormMetaRequest): Response<APIResponse<UserSymptomsEntity>> = apiService.getFormMetadata(request)

    override suspend fun postOfflineSync(request: Map<String, Any>): Response<SyncResponse> = apiService.postOfflineSyncData(request)

    override suspend fun getOfflineSyncStatus(request: RequestGetSyncStatus): Response<SyncResponse> = apiService.getOfflineSyncStatus(request)

    override suspend fun fetchSyncedHouseholds(request: RequestAllEntities): Response<ResponseSyncedHouseholds> = apiService.fetchSyncedHouseholds(request)

    override suspend fun fetchSyncedMembers(request: RequestAllEntities): Response<ResponseSyncedMembers> = apiService.fetchSyncedMembers(request)

    override suspend fun fetchSyncedFollowUps(request: RequestAllEntities): Response<ResponseSyncedFollowUps> = apiService.fetchSyncedFollowUps(request)

    override suspend fun fetchMemberAssessmentHistory(request: RequestAllEntities): Response<List<MemberAssessmentHistoryEntity>> =
        apiService.fetchMemberAssessmentHistory(request)

    override suspend fun getMemberDetails(request: RequestMemberDetails): Response<ResponseBody> = apiService.getMemberDetails(request)

    override suspend fun getPatient(request: PatientDetailRequest): Response<APIResponse<PatientListRespModel>> = apiService.getPatient(request)

    override suspend fun getPrescriptionList(request: PrescriptionListRequest): Response<APIResponse<ArrayList<Prescription>>> =
        apiService.getPrescriptionList(request)

    override suspend fun getPrescription(request: ReferralDetailRequest): Response<APIResponse<HistoryEntity>> = apiService.getPrescription(request)

    override suspend fun createLabTest(request: LabTestCreateRequest): Response<APIResponse<Map<String, Any>>> = apiService.createLabTest(request)

    override suspend fun getLabTestList(request: LabTestListRequest): Response<APIResponse<ArrayList<LabTestListResponse>>> = apiService.getLabTestList(request)

    override suspend fun removeLabTest(request: RemoveLabTestRequest): Response<APIResponse<Map<String, Any>>> = apiService.removeLabTest(request)

    override suspend fun getInvestigation(request: ReferralDetailRequest): Response<APIResponse<HistoryEntity>> =
        apiService.getInvestigationHistoryList(request)

    override suspend fun forgotPassword(
        email: String,
        clientConstant: String,
    ): Response<APIResponse<String?>> = apiService.forgotPassword(email, clientConstant)

    override suspend fun verifyToken(token: String): Response<APIResponse<String?>> = apiService.verifyToken(token)

    override suspend fun resetPassword(
        token: String,
        request: RequestChangePassword,
    ): Response<APIResponse<ResponseChangePassword>> = apiService.resetPassword(token, request)

    override suspend fun checkAppVersion(): Response<APIResponse<Boolean>> = apiService.checkAppVersion()

    override suspend fun getConfigVersion(): Response<APIResponse<Long>> = apiService.getConfigVersion()

    override suspend fun bpLogList(request: BPBGListModel): Response<APIResponse<BPBGListModel>> = apiService.bpLogList(request)

    override suspend fun glucoseLogList(request: BPBGListModel): Response<APIResponse<BPBGListModel>> = apiService.glucoseLogList(request)

    override suspend fun createPatientVisit(request: PatientVisitRequest): Response<APIResponse<PatientVisitResponse>> = apiService.createPatientVisit(request)

    override suspend fun createConfirmDiagonsis(request: NCDDiagnosisRequestResponse): Response<APIResponse<HashMap<String, Any>>> =
        apiService.createConfirmDiagonsis(request)

    override suspend fun getPrescriptionDispenseList(request: DispenseUpdateRequest): Response<APIResponse<ArrayList<DispensePrescriptionResponse>>> =
        apiService.getPrescriptionDispenseList(request)

    override suspend fun updateDispensePrescription(request: DispensePrescriptionRequest): Response<APIResponse<DispenseUpdateResponse>> =
        apiService.updateDispensePrescription(request)

    override suspend fun getDispensePrescriptionHistory(request: DispenseUpdateRequest): Response<APIResponse<ArrayList<DispensePrescriptionResponse>>> =
        apiService.getDispensePrescriptionHistory(request)

    override suspend fun ncdUpdatePatientDetail(request: HashMap<String, Any>): Response<APIResponse<HashMap<String, Any>>> =
        apiService.ncdUpdatePatientDetail(request)

    override suspend fun updateDeviceDetails(request: DeviceDetails): Response<APIResponse<DeviceDetails>> = apiService.updateDeviceDetails(request)

    override suspend fun cultureLocaleUpdate(request: CultureLocaleModel): Response<APIResponse<HashMap<String, Any>>> = apiService.cultureLocaleUpdate(request)

    override suspend fun createSupportRequest(request: NCDSupportRequest): Response<APIResponse<String>> = apiService.createSupportRequest(request)

    override suspend fun sendAppDataToSupport(body: RequestBody): Response<APIResponse<SupportDataResponse>> = apiService.sendAppDataToSupport(body)

    override suspend fun searchPatientById(request: PatientDataModel): APIResponse<ArrayList<PatientListResModel>> = apiService.searchPatientById(request)

    override suspend fun patientFollowUpList(request: PatientDataModel): APIResponse<ArrayList<PatientListResModel>> = apiService.patientFollowUpList(request)

    override suspend fun patientFollowUpListV2(request: PatientDataModel): APIResponse<ArrayList<PatientListResModel>> =
        apiService.patientFollowUpListV2(request)

    override suspend fun patientsList(request: PatientDataModel): APIResponse<ArrayList<PatientListResModel>> = apiService.patientList(request)

    override suspend fun validatePatient(request: JsonObject): Response<APIResponse<Boolean>> = apiService.validatePatient(request)

    override suspend fun createPatient(request: JsonObject): Response<APIResponse<PatientCreateResponse>> = apiService.createPatient(request)

    override suspend fun validateQRCodeValidation(qrCodeRequest: QRCodeRequest): Response<QRCodeResponse> = apiService.validateQRCodeValidation(qrCodeRequest)

    override suspend fun getPatientDetails(request: PatientDetailRequest): Response<APIResponse<PatientDetailsModel>> = apiService.getPatientDetails(request)

    override suspend fun searchMedication(request: MedicationSearchReqModel): Response<APIResponse<ArrayList<PrescriptionModel>>> =
        apiService.searchMedication(request)

    override suspend fun getPatientMedicalReviewSummary(request: MedicalReviewBaseRequest): Response<APIResponse<SummaryResponse>> =
        apiService.getPatientMedicalReviewSummary(request)

    override suspend fun getScreeningDetails(request: RequestPatientDetail): Response<APIResponse<ResponsePatientDetail>> =
        apiService.getScreeningDetails(request)

    override suspend fun medicationList(request: MedicationSearchReqModel): Response<APIResponse<ArrayList<PrescriptionModel>>> =
        apiService.medicationList(request)

    override suspend fun createNurseMedicalReview(request: NurseMrRequestModel): Response<APIResponse<NurseCreateResponse>> =
        apiService.createNurseMedicalReview(request)

    override suspend fun getPatientLabTestRecommendation(request: InvestigationReq): Response<APIResponse<List<ResLabTestRecommendations>>> =
        apiService.getPatientLabTestRecommendation(request)

    override suspend fun reviewLabTestResult(request: HashMap<String, Any>): Response<APIResponse<HashMap<String, Any>>> =
        apiService.reviewLabTestResult(request)

    override suspend fun updatePrescribedFacility(request: UpdatePrescribedFacilityRequest): Response<APIResponse<Boolean>> =
        apiService.updatePrescribedFacility(request)

    override suspend fun getPatientFillPrescriptionList(request: FillPrescriptionRequest): Response<APIResponse<ArrayList<FillPrescriptionListResponse>>> =
        apiService.getPatientFillPrescriptionList(request)

    override suspend fun fillPrescriptionUpdate(request: FillPrescriptionUpdateRequest): Response<APIResponse<ArrayList<FillMedicineResponse>>> =
        apiService.fillPrescriptionUpdate(request)

    override suspend fun getPrescriptionRefillHistory(
        request: org.medtroniclabs.uhis.data.registration.PatientPrescriptionModel,
    ): Response<APIResponse<ArrayList<PrescriptionRefillHistoryResponse>>> = apiService.getPrescriptionRefillHistory(request)

    override suspend fun getProviderDashboardDetails(request: UserDashboardRequest): Response<APIResponse<UserDashboardResponse>> =
        apiService.getProviderDashboardDetails(request)

    override suspend fun getTCPatientRecord(request: PatientDetailsFollowUp) = apiService.getTCPatientRecord(request)

    override suspend fun callRegister(request: RegisterCallRequest) = apiService.callRegister(request)

    override suspend fun getCallRegister(upazilaId: Long?) = apiService.getCallRegister(upazilaId)

    override suspend fun updateStatusCallRegister(request: UpdatePatientCallRegister) = apiService.updateStatusCallRegister(request)

    override suspend fun getDivisions(): Response<APIResponse<ArrayList<DivisionEntity>>> = apiService.getDivisions()

    override suspend fun getDistricts(divisionId: Long): Response<APIResponse<ArrayList<DistrictEntity>>> = apiService.getDistricts(divisionId)

    override suspend fun getUpazilas(districtId: Long): Response<APIResponse<ArrayList<ChiefDomEntity>>> = apiService.getUpazilas(districtId)

    override suspend fun getUnions(upazilaId: Long): Response<APIResponse<ArrayList<VillageEntity>>> = apiService.getUnions(upazilaId)

    override suspend fun getVillages(unionId: Long): Response<APIResponse<ArrayList<SubVillage>>> = apiService.getVillages(unionId)

    override suspend fun getTransferMembers(
        divisionId: Long,
        districtId: Long,
        upazilaId: Long,
        unionId: Long,
        villageId: Long,
        skip: Int,
        limit: Int,
        gender: String?,
        ageRange: String?,
    ): Response<APIResponse<ArrayList<TransferMemberListItem>>> =
        apiService.getTransferMembers(
            divisionId,
            districtId,
            upazilaId,
            unionId,
            villageId,
            skip,
            limit,
            gender,
            ageRange,
        )
}
