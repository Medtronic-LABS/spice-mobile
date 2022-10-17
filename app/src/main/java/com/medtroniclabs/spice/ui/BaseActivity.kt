package com.medtroniclabs.spice.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.util.Base64
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.tasks.Task
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.integrity.IntegrityManagerFactory
import com.google.android.play.core.integrity.IntegrityTokenRequest
import com.google.android.play.core.integrity.IntegrityTokenResponse
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.jackson2.JacksonFactory
import com.google.api.services.playintegrity.v1.PlayIntegrity
import com.google.api.services.playintegrity.v1.PlayIntegrityRequestInitializer
import com.google.api.services.playintegrity.v1.model.DecodeIntegrityTokenRequest
import com.google.api.services.playintegrity.v1.model.TokenPayloadExternal
import com.google.auth.http.HttpCredentialsAdapter
import com.google.auth.oauth2.GoogleCredentials
import com.google.firebase.analytics.FirebaseAnalytics
import com.medtroniclabs.spice.BuildConfig
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.analytics.FirebaseEventConstants
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.custom.CommentsAlertDialog
import com.medtroniclabs.spice.custom.GeneralErrorDialog
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.databinding.ActivityBaseBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams
import com.medtroniclabs.spice.formgeneration.formsupport.CommonUtils
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.boarding.LoginActivity
import com.medtroniclabs.spice.ui.landing.LandingActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.UnsupportedEncodingException
import java.security.InvalidAlgorithmParameterException
import java.security.InvalidKeyException
import java.security.NoSuchAlgorithmException
import java.security.spec.InvalidKeySpecException
import java.security.spec.InvalidParameterSpecException
import java.util.*
import javax.crypto.*
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import kotlin.system.exitProcess


/**
 * Base activity for all activity
 */
@AndroidEntryPoint
open class BaseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBaseBinding

    @Inject
    lateinit var firebaseAnalytics: FirebaseAnalytics

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    lateinit var sessionExpiredBroadcastReceiver: SessionExpiredBroadcastReceiver

    private var downX: Int = 0

    private lateinit var appUpdateManager: AppUpdateManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBaseBinding.inflate(layoutInflater)
        setContentView(binding.root)
        sessionExpiredBroadcastReceiver = SessionExpiredBroadcastReceiver()
        setListener()
        if (BuildConfig.FLAVOR == DefinedParams.Build_Type_Production) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }
        checkInAppUpdate()
    }

    private fun checkInAppUpdate() {
        if (connectivityManager.isNetworkAvailable()) {
            appUpdateManager = AppUpdateManagerFactory.create(this)

            val appUpdateInfoTask = appUpdateManager.appUpdateInfo

            appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
                if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE && appUpdateInfo.isUpdateTypeAllowed(
                        AppUpdateType.IMMEDIATE
                    )
                ) {
                    appUpdateManager.startUpdateFlowForResult(
                        appUpdateInfo,
                        AppUpdateType.IMMEDIATE,
                        this,
                        IntentConstants.APP_UPDATE_REQUEST_CODE
                    )
                }
            }
        }
    }

    private fun setListener() {
        binding.loadingProgress.safeClickListener {

        }
    }


    fun startAsNewActivity(intent: Intent) {
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
    }


    /**
     * method to load screen layout
     * @param view child layout root
     */
    fun setMainContentView(
        view: View,
        isToolbarVisible: Boolean = false,
        title: String? = null,
        isHomeVisible: Boolean = false,
        isBackVisible: Boolean = true,
        callback: (() -> Unit?)? = null,
        callbackHome: (() -> Unit?)? = null,
        homeIcon: Drawable? = null,
        callbackMore: ((view:View) -> Unit?)? = null,
    ) {
        if (isToolbarVisible) {
            binding.toolbar.visibility = View.VISIBLE
        } else {
            binding.toolbar.visibility = View.GONE
        }
        title?.let {
            binding.titleToolbar.text = it
        }

        binding.frameBaseLayout.addView(view)

        if (isHomeVisible) {
            binding.ivHome.visibility = View.VISIBLE
        } else {
            binding.ivHome.visibility = View.INVISIBLE
        }
        if (isBackVisible) {
            binding.ivBack.visibility = View.VISIBLE
        } else {
            binding.ivBack.visibility = View.INVISIBLE
        }
        binding.ivBack.safeClickListener {
            if (callback != null)
                callback.invoke()
            else
                onBackPressed()
        }
        if (homeIcon != null) {
            binding.ivHome.setImageDrawable(homeIcon)
        }else {
           binding.ivHome.setImageDrawable(ContextCompat.getDrawable(this,R.drawable.ic_home_img))
        }
        binding.ivHome.safeClickListener {
            if (homeIcon == null){
                if (callbackHome == null) {
                    redirectToHome()
                } else {
                    callbackHome.invoke()
                }
            } else{
                callbackMore?.invoke(binding.ivHome)
            }
        }
    }

    fun setTitle(title: String) {
        binding.titleToolbar.text = title
    }

    fun hideHomeButton(status: Boolean) {
        if (status) {
            binding.ivHome.visibility = View.INVISIBLE
        } else {
            binding.ivHome.visibility = View.VISIBLE

        }
    }

    fun setToolBarOptions(
        isToolbarVisible: Boolean = false,
        title: String? = null,
        centerTitle: Boolean? = true,
        isHomeVisible: Boolean = false,
        isBackVisible: Boolean = true,
        callback: (() -> Unit?)? = null,
        callbackHome: (() -> Unit?)? = null
    ) {
        if (isToolbarVisible) {
            binding.toolbar.visibility = View.VISIBLE
        } else {
            binding.toolbar.visibility = View.GONE
        }
        title?.let {
            binding.titleToolbar.text = it
        }

        binding.titleToolbar.gravity = Gravity.CENTER

        centerTitle?.let {
            if (!it)
                binding.titleToolbar.gravity = Gravity.START
        }

        if (isHomeVisible) {
            binding.ivHome.visibility = View.VISIBLE
        } else {
            binding.ivHome.visibility = View.INVISIBLE
        }

        if (isBackVisible) {
            binding.ivBack.visibility = View.VISIBLE
        } else {
            binding.ivBack.visibility = View.INVISIBLE
        }
        binding.ivBack.safeClickListener {

            if (callback != null)
                callback.invoke()
            else
                onBackPressed()
        }
        binding.ivHome.safeClickListener {
            callbackHome?.invoke()
        }
    }

    fun setRedRiskPatient(isRedRiskPatient: Boolean?) {
        binding.ivRedAlert.visibility = if (isRedRiskPatient == true) View.VISIBLE else View.GONE
        binding.tvRedAlert.visibility = if (isRedRiskPatient == true) View.VISIBLE else View.GONE
    }

    fun showLoading() {
        binding.loadingProgress.visibility = View.VISIBLE
    }

    fun hideLoading() {
        binding.loadingProgress.visibility = View.GONE
    }

    /**
     * method to showAlert
     */
    fun showAlertWith(
        message: String,
        positiveButtonName: String = getString(R.string.ok),
        isNegativeButtonNeed: Boolean = false,
        negativeButtonName: String = getString(R.string.cancel),
        callback: ((isPositiveResult: Boolean) -> Unit)
    ) {
        val generalErrorDialog = GeneralErrorDialog.newInstance(
            getString(R.string.alert),
            message,
            callback,
            this,
            isNegativeButtonNeed,
            okayButton = positiveButtonName,
            cancelButton = negativeButtonName
        )
        generalErrorDialog.show(supportFragmentManager, GeneralErrorDialog.TAG)
    }

    fun showAlertDialogWithComments(
        title: String? = null,
        message: String,
        positiveButtonName: String = getString(R.string.ok),
        isNegativeButtonNeed: Boolean = false,
        negativeButtonName: String = getString(R.string.cancel),
        showComment: Boolean = true,
        callback: ((isPositiveResult: Boolean, reason: String?) -> Unit)
    ) {
        val dialog = CommentsAlertDialog.newInstance(
            this,
            title,
            message,
            isNegativeButtonNeed,
            positiveButtonName,
            negativeButtonName,
            callback = callback,
            showComment = showComment
        )
        dialog.show(supportFragmentManager, CommentsAlertDialog.TAG)
    }


    fun showErrorDialogue(
        title: String = getString(R.string.error),
        message: String,
        isNegativeButtonNeed: Boolean = false,
        callback: ((isPositiveResult: Boolean) -> Unit)
    ) {
        val generalErrorDialog =
            GeneralErrorDialog.newInstance(title, message, callback, this, isNegativeButtonNeed)
        val errorFragment = supportFragmentManager.findFragmentByTag(GeneralErrorDialog.TAG)
        if (errorFragment == null)
            generalErrorDialog.show(supportFragmentManager, GeneralErrorDialog.TAG)
    }

    override fun onStart() {
        super.onStart()
        connectivityManager.registerConnectionObserver(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        connectivityManager.unregisterConnectionObserver(this)
    }

    fun hideBackButton() {
        binding.ivBack.visibility = View.INVISIBLE
    }

    fun showBackButton() {
        binding.ivBack.visibility = View.VISIBLE
    }

    fun onHomeIconClicked() {
        showErrorDialogue(getString(R.string.alert), getString(R.string.exit_reason), true) {
            if (it) {
                startAsNewActivity(Intent(this, LandingActivity::class.java))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        LocalBroadcastManager.getInstance(this).registerReceiver(
            sessionExpiredBroadcastReceiver,
            IntentFilter(
                IntentConstants.ACTION_SESSION_EXPIRED
            )
        )
        if (this::appUpdateManager.isInitialized) {
            appUpdateManager.appUpdateInfo.addOnSuccessListener { appUpdateInfo ->
                if (appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                    appUpdateManager.startUpdateFlowForResult(
                        appUpdateInfo,
                        AppUpdateType.IMMEDIATE,
                        this,
                        IntentConstants.APP_UPDATE_REQUEST_CODE
                    )
                }
            }
        }
    }

    /*
    https://issuetracker.google.com/issues/181785653
     */
    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == IntentConstants.APP_UPDATE_REQUEST_CODE) {
            if (resultCode == RESULT_CANCELED) {
                finishAffinity()
                exitProcess(0)
            }
        }
    }

    override fun onPause() {
        LocalBroadcastManager.getInstance(this).unregisterReceiver(
            sessionExpiredBroadcastReceiver
        )
        super.onPause()
    }

    /**
     * Receiver for session expired broadcasts from [Retrofit API].
     */
    inner class SessionExpiredBroadcastReceiver : BroadcastReceiver() {

        override fun onReceive(context: Context, intent: Intent) {
            val sessionExpired = intent.getBooleanExtra(IntentConstants.NCD_SESSION, false)
            if (sessionExpired) {
                showErrorDialogue(
                    getString(R.string.alert),
                    getString(R.string.session_expired),
                    false
                ) { status ->
                    if (status) {
                        SecuredPreference.clear()
                        val i = Intent(context, LoginActivity::class.java)
                        i.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        context.startActivity(i)
                    }
                }
            }
        }
    }

    fun checkDeviceDetails() {
        if (BuildConfig.FLAVOR != DefinedParams.Build_Type_Development) {
            if (CommonUtils.isEmulator() || isDeviceRooted()) {
                showDeviceError()
            } else {
                if (GoogleApiAvailability.getInstance()
                        .isGooglePlayServicesAvailable(applicationContext) == ConnectionResult.SUCCESS
                ) {
//                    isRootedDevice { isRooted ->
//                        if (isRooted) {
//                            showDeviceError()
//                        }
//                    }
                } else {
                    showDeviceError()
                }
            }
        }
    }

    private fun showDeviceError() {
        showErrorDialogue(
            getString(R.string.error),
            getString(R.string.emulator_not_supported),
            callback = {
                finish()
                exitProcess(0)
            })
    }

    private fun isRootedDevice(isRootedDevice: ((isRooted: Boolean) -> Unit)) {
        try {
            val integrityManager = IntegrityManagerFactory.create(applicationContext)
            val integrityTokenResponse: Task<IntegrityTokenResponse> =
                integrityManager.requestIntegrityToken(
                    IntegrityTokenRequest.builder()
                        .setNonce(UUID.randomUUID().toString())
                        .setCloudProjectNumber(BuildConfig.PLAY_INTEGRITY.toLong())
                        .build()
                )

            integrityTokenResponse.addOnSuccessListener { response ->
                validateToken(response.token(), isRootedDevice)
            }
        } catch (e: Exception) {
            isRootedDevice.invoke(false)
        }
    }

    private fun validateToken(token: String, isRootedDevice: ((isRooted: Boolean) -> Unit)) {
        try {
            val decodeIntegrityTokenRequest = DecodeIntegrityTokenRequest()
            decodeIntegrityTokenRequest.integrityToken = token

            val googleCredentials = GoogleCredentials.fromStream(assets.open("SPICE.json"))
            val httpRequestInitializer = HttpCredentialsAdapter(googleCredentials)

            val playIntegrity =
                PlayIntegrity.Builder(NetHttpTransport(), JacksonFactory(), httpRequestInitializer)
                    .setApplicationName(getString(R.string.app_name))
                    .setGoogleClientRequestInitializer(PlayIntegrityRequestInitializer()).build()

            CoroutineScope(Dispatchers.IO).launch {
                val decodeIntegrityTokenResponse = playIntegrity.v1()
                    .decodeIntegrityToken(BuildConfig.APPLICATION_ID, decodeIntegrityTokenRequest)
                    .execute()

                checkPlayIntegrity(
                    decodeIntegrityTokenResponse.tokenPayloadExternal,
                    isRootedDevice
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun checkPlayIntegrity(
        tokenPayloadExternal: TokenPayloadExternal?,
        isRootedDevice: ((isRooted: Boolean) -> Unit)
    ) {
        println(tokenPayloadExternal.toString())
        val list = tokenPayloadExternal?.deviceIntegrity?.deviceRecognitionVerdict
        if (list.isNullOrEmpty())
            isRootedDevice.invoke(true)
    }

    private fun isDeviceRooted(): Boolean {
        return checkRootMethod1() || checkRootMethod2() || checkRootMethod3()
    }

    private fun checkRootMethod1(): Boolean {
        val buildTags = Build.TAGS
        return buildTags != null && buildTags.contains("test-keys")
    }

    private fun checkRootMethod2(): Boolean {
        val paths = arrayOf(
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su"
        )
        for (path in paths) {
            if (File(path).exists()) return true
        }
        return false
    }

    private fun checkRootMethod3(): Boolean {
        var process: Process? = null
        return try {
            process = Runtime.getRuntime().exec(arrayOf("/system/xbin/which", "su"))
            val `in` = BufferedReader(InputStreamReader(process.inputStream))
            `in`.readLine() != null
        } catch (t: Throwable) {
            false
        } finally {
            process?.destroy()
        }
    }

    @Throws(
        NoSuchAlgorithmException::class,
        NoSuchPaddingException::class,
        InvalidKeyException::class,
        InvalidParameterSpecException::class,
        IllegalBlockSizeException::class,
        BadPaddingException::class,
        UnsupportedEncodingException::class
    )
    open fun encryptMsg(message: String, secret: SecretKey): String {
        val cipher = Cipher.getInstance(getString(R.string.encryption_scheme))
        cipher.init(Cipher.ENCRYPT_MODE, secret)
        val cipherText: ByteArray = cipher.doFinal(message.toByteArray(charset("UTF-8")))
        return Base64.encodeToString(cipherText, Base64.NO_WRAP)
    }

    @Throws(
        NoSuchPaddingException::class,
        NoSuchAlgorithmException::class,
        InvalidParameterSpecException::class,
        InvalidAlgorithmParameterException::class,
        InvalidKeyException::class,
        BadPaddingException::class,
        IllegalBlockSizeException::class,
        UnsupportedEncodingException::class
    )
    open fun decryptMsg(cipherText: String, secret: SecretKey): String {
        val cipher = Cipher.getInstance(getString(R.string.encryption_scheme))
        cipher.init(Cipher.DECRYPT_MODE, secret)
        val decode =
            Base64.decode(cipherText, Base64.NO_WRAP)
        return String(cipher.doFinal(decode), charset("UTF-8"))
    }

    @Throws(NoSuchAlgorithmException::class, InvalidKeySpecException::class)
    open fun generateKey(key: String): SecretKey {
        return SecretKeySpec(key.toByteArray(), "AES")
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            downX = event.rawX.toInt()
        }
        if (event.action == MotionEvent.ACTION_UP) {
            val v = currentFocus
            if (v is EditText) {
                val x = event.rawX.toInt()
                val y = event.rawY.toInt()
                //Was it a scroll - If skip all
                if (Math.abs(downX - x) > 5) {
                    return super.dispatchTouchEvent(event)
                }
                val reducePx = 2
                val outRect = Rect()
                v.getGlobalVisibleRect(outRect)
                //Bounding box is to big, reduce it just a little bit
                outRect.inset(reducePx, reducePx)
                if (!outRect.contains(x, y)) {
                    v.clearFocus()
                    var touchTargetIsEditText = false
                    //Check if another editText has been touched
                    for (vi in v.getRootView().touchables) {
                        if (vi is EditText) {
                            val clickedViewRect = Rect()
                            vi.getGlobalVisibleRect(clickedViewRect)
                            //Bounding box is to big, reduce it just a little bit
                            clickedViewRect.inset(reducePx, reducePx)
                            if (clickedViewRect.contains(x, y)) {
                                touchTargetIsEditText = true
                                break
                            }
                        }
                    }
                    if (!touchTargetIsEditText) {
                        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
                        imm.hideSoftInputFromWindow(v.getWindowToken(), 0)
                    }
                }
            }
        }
        return super.dispatchTouchEvent(event)
    }

    fun redirectToHome() {
        startAsNewActivity(Intent(this, LandingActivity::class.java))
    }

    fun logFirebaseEvent(eventName: FirebaseEventConstants, bundle: Bundle? = null) {
        val eventBundle = bundle ?: Bundle()
        eventBundle.putString(
            FirebaseEventConstants.user_role.name,
            SecuredPreference.getSelectedSiteEntity()?.role
        )
        firebaseAnalytics.logEvent(eventName.name, eventBundle)
    }
}