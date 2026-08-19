package org.medtroniclabs.uhis.repo

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.medtroniclabs.uhis.data.APIResponse
import org.medtroniclabs.uhis.data.PrescriptionListRequest
import org.medtroniclabs.uhis.data.medicalreview.ResLabTestRecommendations
import org.medtroniclabs.uhis.data.model.MedicalReviewBaseRequest
import org.medtroniclabs.uhis.data.model.PatientDetailsFollowUp
import org.medtroniclabs.uhis.data.model.RegisterCallRequest
import org.medtroniclabs.uhis.data.model.RegisterCallResponse
import org.medtroniclabs.uhis.data.model.UpdatePatientCallRegister
import org.medtroniclabs.uhis.data.ncd.BPBGListModel
import org.medtroniclabs.uhis.data.ncd.NCDDiagnosisRequestResponse
import org.medtroniclabs.uhis.data.ncd.PatientVisitRequest
import org.medtroniclabs.uhis.data.registration.ConfirmDiagnosesRequest
import org.medtroniclabs.uhis.data.registration.FillPrescriptionRequest
import org.medtroniclabs.uhis.data.registration.FillPrescriptionUpdateRequest
import org.medtroniclabs.uhis.data.registration.InvestigationReq
import org.medtroniclabs.uhis.data.registration.MedicationSearchReqModel
import org.medtroniclabs.uhis.data.registration.NurseMrRequestModel
import org.medtroniclabs.uhis.data.registration.RequestPatientDetail
import org.medtroniclabs.uhis.data.registration.UpdatePrescribedFacilityRequest
import org.medtroniclabs.uhis.data.telesupport.TCPatientDetailsResponse
import org.medtroniclabs.uhis.db.entity.ChiefDomEntity
import org.medtroniclabs.uhis.db.entity.DistrictEntity
import org.medtroniclabs.uhis.db.entity.HealthFacilityEntity
import org.medtroniclabs.uhis.db.entity.RiskClassificationModel
import org.medtroniclabs.uhis.db.local.RoomHelper
import org.medtroniclabs.uhis.model.LabTestListRequest
import org.medtroniclabs.uhis.model.PatientDetailRequest
import org.medtroniclabs.uhis.model.ReferralDetailRequest
import org.medtroniclabs.uhis.network.ApiHelper
import org.medtroniclabs.uhis.ui.assessment.AssessmentDefinedParams
import retrofit2.Response
import java.lang.reflect.Type
import javax.inject.Inject

class MedicalReviewRepository @Inject constructor(
    private var apiHelper: ApiHelper,
    private var roomHelper: RoomHelper,
) {
    suspend fun getPatientDetails(request: PatientDetailRequest) = apiHelper.getPatientDetails(request)

    suspend fun bpLogList(request: BPBGListModel): Response<APIResponse<BPBGListModel>> = apiHelper.bpLogList(request)

    suspend fun riskFactorListing() = roomHelper.getAllRiskFactorEntityList()

    suspend fun loadRiskClassificationModels(): ArrayList<RiskClassificationModel> {
        val riskFactors = riskFactorListing()
        if (riskFactors.isEmpty()) return arrayListOf()
        val baseType: Type = object : TypeToken<ArrayList<RiskClassificationModel>>() {}.type
        return Gson().fromJson<ArrayList<RiskClassificationModel>>(
            riskFactors[0].nonLabEntity,
            baseType,
        ) ?: arrayListOf()
    }

    suspend fun glucoseLogList(request: BPBGListModel): Response<APIResponse<BPBGListModel>> = apiHelper.glucoseLogList(request)

    suspend fun searchMedication(request: MedicationSearchReqModel) = apiHelper.searchMedication(request)

    suspend fun updateConfirmDiagnosis(request: NCDDiagnosisRequestResponse) = apiHelper.createConfirmDiagonsis(request)

    suspend fun getPatientMedicalReviewSummary(request: MedicalReviewBaseRequest) = apiHelper.getPatientMedicalReviewSummary(request)

    suspend fun getScreeningDetails(request: RequestPatientDetail) = apiHelper.getScreeningDetails(request)

    suspend fun getUpazilaList(): Any = roomHelper.getUpazilaList()

    suspend fun getAllChiefDoms(): List<ChiefDomEntity> = roomHelper.getAllChiefDoms()

    suspend fun getChiefDomsByDistrictId(districtId: Long): List<ChiefDomEntity> = roomHelper.getChiefDomsByDistrictId(districtId)

    suspend fun getDivisionList(countryId: Long) = roomHelper.getDivisions(countryId)

    suspend fun getDistrictList(): List<DistrictEntity> = roomHelper.getAllDistricts()

    suspend fun getDiagnosisList() = roomHelper.getDiagnosisList()

    suspend fun getShortageReasonList(type: String) = roomHelper.getShortageReason(type)

    suspend fun medicationList(request: MedicationSearchReqModel) = apiHelper.medicationList(request)

    suspend fun getDiagnosis(
        gender: ArrayList<String>,
        type: ArrayList<String>,
    ) = roomHelper.getDiagnosis(gender, type)

    suspend fun createNurseMedicalReview(request: NurseMrRequestModel) = apiHelper.createNurseMedicalReview(request)

    suspend fun getCommunityClinicFacilities(): List<HealthFacilityEntity> =
        roomHelper.getHealthFacilitiesByType(AssessmentDefinedParams.FACILITY_TYPE_COMMUNITY_CLINIC)

    suspend fun getPrescriptionList(request: PrescriptionListRequest) = apiHelper.getPrescriptionList(request)

    suspend fun getDosageFrequencyList() = roomHelper.getDosageFrequencyList()

    suspend fun getPatientPrescriptionHistoryList(request: ReferralDetailRequest) = apiHelper.getPrescription(request)

    suspend fun getUnitList(type: String) = roomHelper.getUnitList(type)

    suspend fun getPatientLabTestHistory(request: ReferralDetailRequest) = apiHelper.getInvestigation(request)

    suspend fun getPatientLabTestRecommendation(request: InvestigationReq): Response<APIResponse<List<ResLabTestRecommendations>>> =
        apiHelper.getPatientLabTestRecommendation(request)

    suspend fun getPatientLabTests(request: LabTestListRequest) = apiHelper.getLabTestList(request)

    suspend fun reviewLabTestResult(request: HashMap<String, Any>) = apiHelper.reviewLabTestResult(request)

    suspend fun updatePrescribedFacility(request: UpdatePrescribedFacilityRequest) = apiHelper.updatePrescribedFacility(request)

    suspend fun getPatientFillPrescriptionList(request: FillPrescriptionRequest) = apiHelper.getPatientFillPrescriptionList(request)

    suspend fun fillPrescriptionUpdate(request: FillPrescriptionUpdateRequest) = apiHelper.fillPrescriptionUpdate(request)

    suspend fun getPrescriptionRefillHistory(request: org.medtroniclabs.uhis.data.registration.PatientPrescriptionModel) =
        apiHelper.getPrescriptionRefillHistory(request)

    suspend fun createPatientVisit(request: PatientVisitRequest) = apiHelper.createPatientVisit(request)

    suspend fun getPatientCallRegister(): Response<APIResponse<RegisterCallResponse>> = apiHelper.getCallRegister()

    suspend fun updatePatientCallRegister(request: UpdatePatientCallRegister): Response<APIResponse<UpdatePatientCallRegister>> =
        apiHelper.updateStatusCallRegister(request)

    suspend fun getTCPatientRecord(request: PatientDetailsFollowUp): Response<APIResponse<TCPatientDetailsResponse>> = apiHelper.getTCPatientRecord(request)

    suspend fun patientCallRegister(registerCallRequest: RegisterCallRequest): Response<APIResponse<RegisterCallResponse>> =
        apiHelper.callRegister(registerCallRequest)
}
