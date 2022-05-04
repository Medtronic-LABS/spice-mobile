package com.medtroniclabs.spice.ui

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.content.Intent
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.ui.boarding.LoginActivity
import com.medtroniclabs.spice.ui.landing.LandingActivity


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