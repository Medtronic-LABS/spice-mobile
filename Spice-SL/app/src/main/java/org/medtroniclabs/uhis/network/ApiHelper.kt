package org.medtroniclabs.uhis.network

import com.google.gson.JsonObject
import okhttp3.MultipartBody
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
import org.medtroniclabs.uhis.data.model.RegisterCallResponse as ModelRegisterCallResponse

interface ApiHelper {
    suspend fun doLogin(loginRequest: MultipartBody): Response<LoginResponse>

    suspend fun getMetaDataInformation(): Response<APIResponse<MetaDataResponse>>

    suspend fun getForms(formRequest: FormRequest): Response<APIResponse<FormResponse>>

    suspend fun getFormMetadata(request: FormMetaRequest): Response<APIResponse<UserSymptomsEntity>>

    suspend fun postOfflineSync(request: Map<String, Any>): Response<SyncResponse>

    suspend fun getOfflineSyncStatus(request: RequestGetSyncStatus): Response<SyncResponse>

    /** See [ApiService.fetchSyncedHouseholds]. */
    suspend fun fetchSyncedHouseholds(request: RequestAllEntities): Response<ResponseSyncedHouseholds>

    /** See [ApiService.fetchSyncedMembers]. */
    suspend fun fetchSyncedMembers(request: RequestAllEntities): Response<ResponseSyncedMembers>

    /** See [ApiService.fetchSyncedFollowUps]. */
    suspend fun fetchSyncedFollowUps(request: RequestAllEntities): Response<ResponseSyncedFollowUps>

    suspend fun fetchMemberAssessmentHistory(request: RequestAllEntities): Response<List<MemberAssessmentHistoryEntity>>

    suspend fun getMemberDetails(request: RequestMemberDetails): Response<ResponseBody>

    suspend fun getPatient(request: PatientDetailRequest): Response<APIResponse<PatientListRespModel>>

    suspend fun getPrescriptionList(request: PrescriptionListRequest): Response<APIResponse<ArrayList<Prescription>>>

    suspend fun getPrescription(request: ReferralDetailRequest): Response<APIResponse<HistoryEntity>>

    suspend fun createLabTest(request: LabTestCreateRequest): Response<APIResponse<Map<String, Any>>>

    suspend fun getLabTestList(request: LabTestListRequest): Response<APIResponse<ArrayList<LabTestListResponse>>>

    suspend fun removeLabTest(request: RemoveLabTestRequest): Response<APIResponse<Map<String, Any>>>

    suspend fun getInvestigation(request: ReferralDetailRequest): Response<APIResponse<HistoryEntity>>

    suspend fun forgotPassword(
        email: String,
        clientConstant: String,
    ): Response<APIResponse<String?>>

    suspend fun verifyToken(token: String): Response<APIResponse<String?>>

    suspend fun resetPassword(
        token: String,
        request: RequestChangePassword,
    ): Response<APIResponse<ResponseChangePassword>>

    suspend fun checkAppVersion(): Response<APIResponse<Boolean>>

    suspend fun getConfigVersion(): Response<APIResponse<Long>>

    suspend fun bpLogList(request: BPBGListModel): Response<APIResponse<BPBGListModel>>

    suspend fun glucoseLogList(request: BPBGListModel): Response<APIResponse<BPBGListModel>>

    suspend fun createPatientVisit(request: PatientVisitRequest): Response<APIResponse<PatientVisitResponse>>

    suspend fun createConfirmDiagonsis(request: NCDDiagnosisRequestResponse): Response<APIResponse<HashMap<String, Any>>>

    suspend fun getPrescriptionDispenseList(request: DispenseUpdateRequest): Response<APIResponse<ArrayList<DispensePrescriptionResponse>>>

    suspend fun updateDispensePrescription(request: DispensePrescriptionRequest): Response<APIResponse<DispenseUpdateResponse>>

    suspend fun getDispensePrescriptionHistory(request: DispenseUpdateRequest): Response<APIResponse<ArrayList<DispensePrescriptionResponse>>>

    suspend fun ncdUpdatePatientDetail(request: HashMap<String, Any>): Response<APIResponse<HashMap<String, Any>>>

    suspend fun updateDeviceDetails(request: DeviceDetails): Response<APIResponse<DeviceDetails>>

    suspend fun cultureLocaleUpdate(request: CultureLocaleModel): Response<APIResponse<HashMap<String, Any>>>

    suspend fun createSupportRequest(request: NCDSupportRequest): Response<APIResponse<String>>

    suspend fun sendAppDataToSupport(body: RequestBody): Response<APIResponse<SupportDataResponse>>

    suspend fun patientFollowUpList(request: PatientDataModel): APIResponse<ArrayList<PatientListResModel>>

    suspend fun patientFollowUpListV2(request: PatientDataModel): APIResponse<ArrayList<PatientListResModel>>

    suspend fun searchPatientById(request: PatientDataModel): APIResponse<ArrayList<PatientListResModel>>

    suspend fun patientsList(request: PatientDataModel): APIResponse<ArrayList<PatientListResModel>>

    suspend fun validatePatient(request: JsonObject): Response<APIResponse<Boolean>>

    suspend fun createPatient(request: JsonObject): Response<APIResponse<PatientCreateResponse>>

    suspend fun validateQRCodeValidation(qrCodeRequest: QRCodeRequest): Response<QRCodeResponse>

    suspend fun getPatientDetails(request: PatientDetailRequest): Response<APIResponse<PatientDetailsModel>>

    suspend fun searchMedication(request: MedicationSearchReqModel): Response<APIResponse<ArrayList<PrescriptionModel>>>

    suspend fun getPatientMedicalReviewSummary(request: MedicalReviewBaseRequest): Response<APIResponse<SummaryResponse>>

    suspend fun getScreeningDetails(request: RequestPatientDetail): Response<APIResponse<ResponsePatientDetail>>

    suspend fun medicationList(request: MedicationSearchReqModel): Response<APIResponse<ArrayList<PrescriptionModel>>>

    suspend fun createNurseMedicalReview(request: NurseMrRequestModel): Response<APIResponse<NurseCreateResponse>>

    suspend fun getPatientLabTestRecommendation(request: InvestigationReq): Response<APIResponse<List<ResLabTestRecommendations>>>

    suspend fun reviewLabTestResult(request: HashMap<String, Any>): Response<APIResponse<HashMap<String, Any>>>

    suspend fun updatePrescribedFacility(request: UpdatePrescribedFacilityRequest): Response<APIResponse<Boolean>>

    suspend fun getPatientFillPrescriptionList(request: FillPrescriptionRequest): Response<APIResponse<ArrayList<FillPrescriptionListResponse>>>

    suspend fun fillPrescriptionUpdate(request: FillPrescriptionUpdateRequest): Response<APIResponse<ArrayList<FillMedicineResponse>>>

    suspend fun getPrescriptionRefillHistory(
        request: org.medtroniclabs.uhis.data.registration.PatientPrescriptionModel,
    ): Response<APIResponse<ArrayList<PrescriptionRefillHistoryResponse>>>

    suspend fun getProviderDashboardDetails(request: UserDashboardRequest): Response<APIResponse<UserDashboardResponse>>

    suspend fun getTCPatientRecord(
        @Body request: PatientDetailsFollowUp,
    ): Response<APIResponse<TCPatientDetailsResponse>>

    suspend fun callRegister(
        @Body request: RegisterCallRequest,
    ): Response<APIResponse<ModelRegisterCallResponse>>

    suspend fun getCallRegister(upazilaId: Long?): Response<APIResponse<ModelRegisterCallResponse>>

    suspend fun updateStatusCallRegister(
        @Body request: UpdatePatientCallRegister,
    ): Response<APIResponse<UpdatePatientCallRegister>>

    /** See [ApiService.getDivisions]. */
    suspend fun getDivisions(): Response<APIResponse<ArrayList<DivisionEntity>>>

    /** See [ApiService.getDistricts]. */
    suspend fun getDistricts(divisionId: Long): Response<APIResponse<ArrayList<DistrictEntity>>>

    /** See [ApiService.getUpazilas]. */
    suspend fun getUpazilas(districtId: Long): Response<APIResponse<ArrayList<ChiefDomEntity>>>

    /** See [ApiService.getUnions]. */
    suspend fun getUnions(upazilaId: Long): Response<APIResponse<ArrayList<VillageEntity>>>

    /** See [ApiService.getVillages]. */
    suspend fun getVillages(unionId: Long): Response<APIResponse<ArrayList<SubVillage>>>

    /** See [ApiService.getTransferMembers]. */
    suspend fun getTransferMembers(
        divisionId: Long,
        districtId: Long,
        upazilaId: Long,
        unionId: Long,
        villageId: Long,
        skip: Int = 0,
        limit: Int = 20,
        gender: String? = null,
        ageRange: String? = null,
    ): Response<APIResponse<ArrayList<TransferMemberListItem>>>
}
