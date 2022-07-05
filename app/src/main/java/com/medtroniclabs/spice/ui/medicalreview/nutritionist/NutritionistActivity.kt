package com.medtroniclabs.spice.ui.medicalreview.nutritionist

import android.os.Bundle
import androidx.activity.viewModels
import com.medtroniclabs.spice.databinding.ActivityNutritionistBinding
import com.medtroniclabs.spice.ui.BaseActivity

class NutritionistActivity : BaseActivity() {

    private lateinit var binding: ActivityNutritionistBinding
    private val viewModel: NutritionistViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNutritionistBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            isToolbarVisible = true,
            isBackVisible = true
        )
    }
}