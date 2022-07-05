package com.medtroniclabs.spice.ui.medicalreview.nutritionist

import androidx.lifecycle.ViewModel
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.medicalreview.repo.MedicalReviewRepository
import javax.inject.Inject

class NutritionistViewModel @Inject constructor(
    private val medicalReviewRepo: MedicalReviewRepository
) : ViewModel() {

    @Inject
    lateinit var connectivityManager: ConnectivityManager
}