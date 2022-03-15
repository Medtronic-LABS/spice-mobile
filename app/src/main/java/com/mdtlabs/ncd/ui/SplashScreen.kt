package com.mdtlabs.ncd.ui

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.content.Intent
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.ui.boarding.LoginActivity
import com.mdtlabs.ncd.ui.landing.LandingActivity
import com.mdtlabs.ncd.ui.medicalreview.MedicalReviewBaseActivity


class SplashScreen : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent =
            if (SecuredPreference.getBoolean(SecuredPreference.EnvironmentKey.ISLOGGEDIN.name)) {
                Intent(this, LandingActivity::class.java)
            } else {
                Intent(this, LoginActivity::class.java)
            }
        startActivity(intent)
        finish()
    }
}