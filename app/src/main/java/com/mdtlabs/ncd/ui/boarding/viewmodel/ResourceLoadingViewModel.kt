package com.mdtlabs.ncd.ui.boarding.viewmodel

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.common.TranslateLanguage
import com.mdtlabs.ncd.data.model.RiskFactorResponse
import com.mdtlabs.ncd.db.tables.LanguageEntity
import com.mdtlabs.ncd.db.tables.RiskFactorEntity
import com.mdtlabs.ncd.ui.boarding.repo.OnBoardingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject
import com.google.gson.reflect.TypeToken
import com.mdtlabs.ncd.data.model.RiskClassificationModel
import java.lang.reflect.Type


@HiltViewModel
class ResourceLoadingViewModel @Inject constructor(private val onBoardingRepo: OnBoardingRepository) :
    ViewModel() {

    @Inject
    lateinit var translateLanguage: TranslateLanguage

    val translationComplete = MutableLiveData<Boolean>()

    /**
     * method to fetch language information from the server
     */
    fun fetchLanguageInformation(languageCode: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = onBoardingRepo.getTranslations()
                val responseBody = response.body()
                if (response.isSuccessful && responseBody != null && StringConverter.convertGivenMapToString(
                        responseBody
                    ) != null
                ) {
                    val languageEntity = LanguageEntity(
                        languageDetail = StringConverter.convertGivenMapToString(responseBody)!!
                    )
                    onBoardingRepo.deleteLanguage()
                    onBoardingRepo.insertLanguage(languageEntity) {
                        translateLanguage.setupTranslateLanguage(languageCode) {
                            fetchLabRiskFactor()
                        }
                    }
                } else {
                    Timber.e("error")
                }
            } catch (e: Exception) {
                Timber.e(e)
            }
        }
    }


    private fun fetchLabRiskFactor() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val response = onBoardingRepo.getLabRiskFactor()
                if (response.isSuccessful) {
                    val body = response.body()?.nonlab
                    if (body != null) {
                        val baseType: Type = object : TypeToken<ArrayList<RiskClassificationModel>>() {}.type
                        val resultString = Gson().toJson(
                            body,
                            baseType
                        )
                        onBoardingRepo.insertRiskFactor(RiskFactorEntity(nonLabEntity = resultString))
                        translationComplete.postValue(true)
                    } else {
                        translationComplete.postValue(false)
                    }
                } else {
                    translationComplete.postValue(false)
                }
            } catch (e: Exception) {
                translationComplete.postValue(false)
            }
        }
    }


}