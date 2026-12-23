package org.medtroniclabs.uhis.ui.boarding

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.net.toUri
import androidx.core.view.isVisible
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.BuildConfig
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams.LOGIN_SCREEN
import org.medtroniclabs.uhis.appextensions.getStringForLocale
import org.medtroniclabs.uhis.appextensions.hideKeyboard
import org.medtroniclabs.uhis.appextensions.openPlayStore
import org.medtroniclabs.uhis.appextensions.showToast
import org.medtroniclabs.uhis.common.AppConstants.IS_DIFFERENT_LOGIN
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.EncryptionUtil
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.databinding.ActivityLoginBinding
import org.medtroniclabs.uhis.formgeneration.extension.markMandatory
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.network.ApiBaseUrlProvider
import org.medtroniclabs.uhis.network.DeviceInformation
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.boarding.viewmodel.LoginViewModel
import org.medtroniclabs.uhis.ui.landing.LandingActivity
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class LoginActivity : BaseActivity(), View.OnClickListener {
    private lateinit var binding: ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels()

    @Inject
    lateinit var apiBaseUrlProvider: ApiBaseUrlProvider

    private var unSyncedDataCount = 0
    private val snackBarDuration = 10000
    private var isDifferentUseLogin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        initView()
        setListeners()
        attachObservers()
        createAndSaveDeviceId()
        showDeviceId()
        checkNotificationPermission()
    }

    override fun consumeImeInsets(): Boolean = true

    /**
     * Stores the id from [DeviceInformation.resolveDeviceId] as the DEVICE_ID preference,
     * writing only when it differs from the stored value.
     *
     * Runs before any login, so the stored id is in place by the time requests read it. On
     * installs that saved an older id, this replaces it with the resolved one, so every request
     * that reads DEVICE_ID sends the same id as the login request.
     */
    private fun createAndSaveDeviceId() {
        val deviceId = DeviceInformation.resolveDeviceId(this)
        if (SecuredPreference.getDeviceId() != deviceId) {
            SecuredPreference.putString(SecuredPreference.EnvironmentKey.DEVICE_ID.name, deviceId)
        }
    }

    /**
     * Shows the stored device id at the bottom of the screen, so a user who can't log in can
     * still read it out to support. Long-press copies it to the clipboard.
     */
    private fun showDeviceId() {
        val deviceId = SecuredPreference.getDeviceId().orEmpty()
        binding.tvDeviceId.text = getString(
            R.string.firstname_lastname,
            getString(R.string.device_id),
            deviceId,
        )
        binding.tvDeviceId.setOnLongClickListener {
            CommonUtils.copyToClipboard(this, getString(R.string.device_id), deviceId, getString(R.string.device_id_copied))
            true
        }
    }

    private fun attachObservers() {
        viewModel.unSyncedDataCountLiveData.observe(this) {
            unSyncedDataCount = it
        }
        viewModel.loginResponseLiveData.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }

                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState?.data?.let {
                        SecuredPreference.putString(
                            SecuredPreference.EnvironmentKey.USERNAME.name,
                            it.username,
                        )
                        SecuredPreference.putString(
                            SecuredPreference.EnvironmentKey.PHONE_NUMBER.name,
                            it.phoneNumber,
                        )
                        triggerResourceLoading()
                    }
                }

                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState.optionalData?.let {
                        resourceState.message?.let { message ->
                            showErrorDialogue(
                                title = getString(R.string.alert),
                                message = message,
                                positiveButtonName = getString(R.string.open_play_store),
                            ) { status ->
                                if (status) {
                                    val opened = openPlayStore()
                                    if (!opened) {
                                        showErrorDialogue(message = getString(R.string.please_check_if_play_store_available)) {}
                                    }
                                }
                            }
                        }
                    } ?: resourceState.message?.let { message ->
                        if (message.equals(getString(R.string.invalid_credentials), true)) {
                            showErrorSnackBar(
                                getString(R.string.invalid_credentials_custom),
                                Snackbar.LENGTH_INDEFINITE,
                                snackBarDuration,
                            )
                        } else if (message.equals(getStringForLocale(R.string.disabled_account, Locale.ENGLISH), true)) {
                            showErrorSnackBar(
                                getString(R.string.disabled_account),
                                Snackbar.LENGTH_INDEFINITE,
                                snackBarDuration,
                            )
                        } else if (message.equals(getStringForLocale(R.string.account_locked_multiple_attempts, Locale.ENGLISH), true)) {
                            showErrorSnackBar(
                                getString(R.string.account_locked_multiple_attempts),
                                Snackbar.LENGTH_INDEFINITE,
                                snackBarDuration,
                            )
                        } else {
                            showErrorSnackBar(message)
                        }
                    }
                }
            }
        }
    }

    private fun triggerResourceLoading() {
        val intent = Intent(this@LoginActivity, ResourceLoadingScreen::class.java)
        intent.putExtra(IS_DIFFERENT_LOGIN, isDifferentUseLogin)
        startAsNewActivity(intent)
    }

    private fun handleOfflineLoginSuccess() {
        SecuredPreference.putBoolean(
            SecuredPreference.EnvironmentKey.ISOFFLINELOGIN.name,
            true,
        )
        startAsNewActivity(
            Intent(
                this@LoginActivity,
                LandingActivity::class.java,
            ),
        )
    }

    private fun setListeners() {
        binding.btnLogin.safeClickListener(this)
        binding.tvForgotPassword.safeClickListener(this)
        if (viewModel.isNonProdEnv()) {
            binding.ivPrevious.setOnLongClickListener {
                val uri = apiBaseUrlProvider.current().toUri()
                showToast(uri.host?.substringBefore('.') ?: "")
                true
            }
        }
        apiBaseUrlProvider.attach(this, binding.tvLoginTitle)
    }

    private fun initView() {
        binding.tvUserNameLabel.markMandatory()
        binding.tvPasswordLabel.markMandatory()
        binding.tvForgotPassword.isVisible = BuildConfig.FORGOT_PASSWORD_ENABLED
        val oldUserName =
            SecuredPreference.getString(SecuredPreference.EnvironmentKey.USERNAME.name)
        if (!oldUserName.isNullOrEmpty()) {
            binding.userName.setText(oldUserName)
            binding.userName.isEnabled = false
        }
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.btnLogin -> {
                hideKeyboard(view)
                validateLoginInputs()
            }

            R.id.tvForgotPassword -> {
                val intent = Intent(this, ForgetPasswordActivity::class.java)
                startActivity(intent)
            }
        }
    }

    private fun validateLoginInputs() {
        val userName = binding.userName.text
            .toString()
            .trim()
        val password = binding.password.text
            .toString()
            .trim()

        // Username blank check
        if (userName.isBlank()) {
            binding.tvUserEmailError.visibility = View.VISIBLE
            binding.tvUserEmailError.text = getString(R.string.email_cannot_be_empty)
            return
        }

        // Password blank check
        if (password.isBlank()) {
            binding.tvUserEmailError.visibility = View.GONE
            binding.tvUserPasswordError.visibility = View.VISIBLE
            binding.tvUserPasswordError.text = getString(R.string.password_cannot_be_empty)
            return
        }

        // Validate the username is phone number or email
//        if (userName.contains(DefinedParams.AT_CHAR)) {
//            if (!Validator.isEmailValid(userName)) {
//                binding.tvUserEmailError.visibility = View.VISIBLE
//                binding.tvUserEmailError.text = getString(R.string.email_phone_invalid)
//                return
//            }
//        } else {
//            if (!(Validator.isValidMobileNumber(userName))) {
//                binding.tvUserEmailError.visibility = View.VISIBLE
//                binding.tvUserEmailError.text = getString(R.string.email_phone_invalid)
//                return
//            }
//        }

        // Check network connection and offline login
        binding.tvUserEmailError.visibility = View.GONE
        binding.tvUserPasswordError.visibility = View.GONE
        if (!connectivityManager.isNetworkAvailable()) {
            val isToShowAlert = (
                (
                    (
                        (
                            userName == SecuredPreference.getString(
                                SecuredPreference.EnvironmentKey.USERNAME.name,
                            )
                        ) ||
                            (
                                userName == SecuredPreference.getString(
                                    SecuredPreference.EnvironmentKey.PHONE_NUMBER.name,
                                )
                            )
                    ) &&
                        (
                            EncryptionUtil.getSecurePassword(
                                password,
                            ) == SecuredPreference.getString(
                                SecuredPreference.EnvironmentKey.PASSWORD.name,
                            )
                        )
                )
            )
            if (isToShowAlert && CommonUtils.offlineUsers()) {
                showErrorDialogue(
                    getString(R.string.alert),
                    message = getString(R.string.offline_login_message),
                    isNegativeButtonNeed = true,
                ) { buttonState ->
                    if (buttonState) {
                        handleOfflineLoginSuccess()
                    }
                }
            } else {
                showErrorSnackBar(getString(R.string.no_internet_error))
            }

            return
        }

        // Since we are not allowing to change username.
        // It is unnecessary to check whether same user getting logged in or different user
        // Hence commenting below code.

//        isDifferentUseLogin = false
//        // Check different account login
//        val oldUserName =
//            SecuredPreference.getString(SecuredPreference.EnvironmentKey.USERNAME.name)
//        val oldPhoneNumber =
//            SecuredPreference.getString(SecuredPreference.EnvironmentKey.PHONE_NUMBER.name)
//        val isNumber = userName.matches(Regex(CONTAINS_NUMBER))
//        if (oldUserName != null &&
//            validateNameOrNumber(
//                isNumber,
//                oldPhoneNumber,
//                oldUserName,
//                userName,
//            )
//        ) {
//            if (unSyncedDataCount > 0) {
//                /*showErrorDialogue(
//                    title = getString(R.string.warning_different_login_title),
//                    message = getString(R.string.warning_different_login_message, oldUserName),
//                    positiveButtonName = getString(R.string.okay),
//                    okayBtnEnable = true,
//                ) {
//
//                }*/
//                isDifferentUseLogin = true
//                val spiceUserId = SecuredPreference.getUserId()
//                SecuredPreference.putLong(SecuredPreference.EnvironmentKey.OLD_USER_ID.name, spiceUserId)
//                viewModel.doLogin(this, userName, password)
//            } else { // Different user login so clear last synced at
//                SecuredPreference.remove(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED.name)
//                viewModel.doLogin(this, userName, password)
//            }
//        } else {
        // Same user login in online
        viewModel.doLogin(this, userName, password)
//        }
    }

    private fun validateNameOrNumber(
        isNumber: Boolean,
        oldPhoneNumber: String?,
        oldUserName: String,
        userName: String,
    ): Boolean =
        if (isNumber) {
            oldPhoneNumber != userName
        } else {
            oldUserName != userName
        }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT > 32) {
            if (!shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                requestPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.POST_NOTIFICATIONS,
                    ),
                )
            }
        }
    }

    private val requestPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { _ ->
        }

    override fun getUserJourney(): String = LOGIN_SCREEN
}
