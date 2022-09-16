package com.medtroniclabs.spice.ui.enrollment.viewmodel

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.appextensions.postError
import com.medtroniclabs.spice.appextensions.postLoading
import com.medtroniclabs.spice.appextensions.postSuccess
import com.medtroniclabs.spice.common.StringConverter
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.*
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.model.FormResponseRootModel
import com.medtroniclabs.spice.network.resource.Resource
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.boarding.repo.OnBoardingRepository
import com.medtroniclabs.spice.ui.enrollment.repo.EnrollmentRepository
import com.medtroniclabs.spice.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.reflect.Type
import javax.inject.Inject

@HiltViewModel
class EnrollmentFormBuilderViewModel @Inject constructor(
    private val screeningRepository: ScreeningRepository,
    private val onBoardingRepo: OnBoardingRepository,
    private val enrollmentRepository: EnrollmentRepository
) :
    ViewModel() {

    @Inject
    lateinit var connectivityManager: ConnectivityManager
    var formResponseLiveData = MutableLiveData<Resource<FormResponseRootModel>>()
    var formResponseListLiveData = MutableLiveData<Resource<ArrayList<Pair<String,String>>>>()
    var screeningDetailsLiveData = MutableLiveData<Resource<SearchResponse>>()
    var enrollPatientLiveData = MutableLiveData<Resource<PatientCreateResponse>>()
    var groupedEnrollmentHashMap = HashMap<String, Any>()
    var patient_track_id: String? = null
    var patientNationalId: String = ""
    var assessment_required: Boolean = true
    var list = ArrayList<RiskClassificationModel>()
    var localDataCacheResponse = MutableLiveData<Resource<LocalSpinnerResponse>>()
    var mentalHealthQuestions = MutableLiveData<Resource<LocalSpinnerResponse>>()
    var programListResponse = MutableLiveData<Resource<LocalSpinnerResponse>>()
    var patientInitial: String = ""
    var isFromDirectEnrollment = false
    var screeningId:String ?= null

    fun fetchWorkFlow(formType: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                formResponseLiveData.postLoading()
                val response =
                    screeningRepository.getFormBasedOnType(formType, SecuredPreference.getUserId())
                val formModel =
                    Gson().fromJson(response.formString, FormResponseRootModel::class.java)
                formResponseLiveData.postSuccess(formModel)
            } catch (e: Exception) {
                formResponseLiveData.postError(e.message)
            }
        }
    }

    fun fetchWorkFlow(formTypeOne: String,formTypeTwo: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                formResponseListLiveData.postLoading()
                val formResponseList = screeningRepository.getFormBasedOnType(formTypeOne,formTypeTwo, SecuredPreference.getUserId())
                val list = ArrayList<Pair<String,String>>()
                formResponseList.forEach {
                    list.add(Pair(it.formType,it.formString))
                }
                formResponseListLiveData.postSuccess(list)
            } catch (e: Exception) {
                formResponseListLiveData.postError(e.message)
            }
        }
    }

    fun getRiskEntityList() {
        viewModelScope.launch {
            val resultOne = withContext(Dispatchers.IO) { screeningRepository.riskFactorListing() }
            val baseType: Type = object : TypeToken<ArrayList<RiskClassificationModel>>() {}.type
            if (resultOne.isNotEmpty()) {
                val resultList = Gson().fromJson<ArrayList<RiskClassificationModel>>(
                    resultOne[0].nonLabEntity,
                    baseType
                )
                list.clear()
                list.addAll(resultList)
            }
        }
    }

    fun getScreeningDetails(context: Context, request: ScreeningRequestModel) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if(connectivityManager.isNetworkAvailable()) {
                    screeningDetailsLiveData.postLoading()
                    val response = onBoardingRepo.getScreeningDetails(request)
                    if (response.isSuccessful) {
                        response.body()?.let {
                            screeningDetailsLiveData.postSuccess(it)
                        }
                    } else
                        screeningDetailsLiveData.postError(StringConverter.getErrorMessage(response.errorBody()))
                }
                else
                {
                    screeningDetailsLiveData.postError(context.getString(R.string.no_internet_error))
                }
            } catch (e: Exception) {
                screeningDetailsLiveData.postError()
            }
        }
    }

    fun enrollPatient(context: Context, request: String) {
        val rootJson: JsonObject? = JsonParser().parse(request).asJsonObject

        rootJson?.let {
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    if (connectivityManager.isNetworkAvailable()) {
                        enrollPatientLiveData.postLoading()
                        val response = onBoardingRepo.createPatient(it)
                        if (response.isSuccessful) {
                            response.body()?.let {
                                enrollPatientLiveData.postSuccess(it)
                            }
                        } else
                            enrollPatientLiveData.postError(StringConverter.getErrorMessage(response.errorBody()))
                    }
                    else
                        enrollPatientLiveData.postError(context.getString(R.string.no_internet_error))
                } catch (e: Exception) {
                    enrollPatientLiveData.postError()
                }
            }
        }
    }

    fun loadDataCacheByType(type: String, tag: String, selectedParent: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                when (type) {
                    DefinedParams.country -> {
                        localDataCacheResponse.postLoading()
                        val response = onBoardingRepo.getCountryList()
                        localDataCacheResponse.postValue(
                            Resource(
                                ResourceState.SUCCESS,
                                LocalSpinnerResponse(tag, response)
                            )
                        )
                    }
                    DefinedParams.sub_county -> {
                        localDataCacheResponse.postLoading()
                        val response = onBoardingRepo.getSubCountyList(selectedParent)
                        localDataCacheResponse.postValue(
                            Resource(
                                ResourceState.SUCCESS,
                                LocalSpinnerResponse(tag, response)
                            )
                        )
                    }
                    DefinedParams.county -> {
                        localDataCacheResponse.postLoading()
                        val response = onBoardingRepo.getCountyList(selectedParent)
                        localDataCacheResponse.postValue(
                            Resource(
                                ResourceState.SUCCESS,
                                LocalSpinnerResponse(tag, response)
                            )
                        )
                    }
                    DefinedParams.program -> {
                        programListResponse.postLoading()
                        val response = onBoardingRepo.getProgramList(selectedParent)
                        programListResponse.postValue(
                            Resource(
                                ResourceState.SUCCESS,
                                LocalSpinnerResponse(tag, response)
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                programListResponse.postError()
            }
        }
    }

    fun fetchMentalHealthQuestions(id: String, type: String)
    {
        viewModelScope.launch (Dispatchers.IO) {
            mentalHealthQuestions.postLoading()
            try {
                val questions = onBoardingRepo.getMHQuestionsByType(type = type)
                mentalHealthQuestions.postValue(Resource(ResourceState.SUCCESS, LocalSpinnerResponse(tag = id, response = questions)))
            }
            catch (e: Exception)
            {
                mentalHealthQuestions.postValue(Resource(ResourceState.ERROR))
            }
        }
    }

}