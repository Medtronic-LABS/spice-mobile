package com.medtroniclabs.spice.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.custom.GeneralErrorDialog
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.databinding.ActivityBaseBinding
import com.medtroniclabs.spice.network.utils.ConnectivityManager
import com.medtroniclabs.spice.ui.boarding.LoginActivity
import com.medtroniclabs.spice.ui.landing.LandingActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Base activity for all activity
 */
@AndroidEntryPoint
open class BaseActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBaseBinding

    @Inject
    lateinit var connectivityManager: ConnectivityManager

    lateinit var sessionExpiredBroadcastReceiver: SessionExpiredBroadcastReceiver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBaseBinding.inflate(layoutInflater)
        setContentView(binding.root)
        sessionExpiredBroadcastReceiver = SessionExpiredBroadcastReceiver()
        setListener()
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
    }

    private fun setListener() {
        binding.loadingProgress.setOnClickListener {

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
        binding.ivBack.setOnClickListener {
            if (callback != null)
                callback.invoke()
            else
                onBackPressed()
        }
        binding.ivHome.setOnClickListener {
            callbackHome?.invoke()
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
        binding.ivBack.setOnClickListener {

            if (callback != null)
                callback.invoke()
            else
                onBackPressed()
        }
        binding.ivHome.setOnClickListener {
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
        isPositiveButtonNeed: Boolean = false,
        positiveButtonName: String = getString(R.string.ok),
        isNegativeButtonNeed: Boolean = false,
        negativeButtonName: String = getString(R.string.cancel),
        callback: ((isPositiveResult: Boolean) -> Unit)
    ) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle(null)
        builder.setMessage(message)
        if (isPositiveButtonNeed) {
            builder.setPositiveButton(positiveButtonName) { dialog, _ ->
                dialog.dismiss()
                callback(true)
            }
        }
        if (isNegativeButtonNeed) {
            builder.setNegativeButton(negativeButtonName) { dialog, _ ->
                dialog.dismiss()
                callback(false)
            }
        }
        builder.show()
    }


    fun showErrorDialogue(
        message: String,
        isNegativeButtonNeed: Boolean = false,
        callback: ((isPositiveResult: Boolean) -> Unit)
    ) {
        val generalErrorDialog =
            GeneralErrorDialog.newInstance(message, callback, this, isNegativeButtonNeed)
        generalErrorDialog.show(supportFragmentManager, GeneralErrorDialog.TAG)
    }

    fun showAlertDialog(
        message: String,
        isNegativeButtonNeed: Boolean = false,
        positiveMessage: String,
        negativeMessage: String = getString(R.string.cancel),
        callback: ((isPositiveResult: Boolean) -> Unit)
    ){
        val generalErrorDialog =
            GeneralErrorDialog.newInstance(message, callback, this, isNegativeButtonNeed, okayButton = positiveMessage, cancelButton = negativeMessage)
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
        showErrorDialogue(getString(R.string.exit_reason), true) {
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
                showErrorDialogue(getString(R.string.session_expired), false) { status ->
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

    /*override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        val view = currentFocus
        if (view != null && (ev!!.action === MotionEvent.ACTION_UP || ev!!.action === MotionEvent.ACTION_MOVE)
            && view is EditText && !view.javaClass.name.startsWith("android.webkit.")
        ) {
            val scrcoords = IntArray(2)
            view.getLocationOnScreen(scrcoords)
            val x = ev!!.rawX + view.getLeft() - scrcoords[0]
            val y = ev.rawY + view.getTop() - scrcoords[1]
            if (x < view.getLeft() || x > view.getRight() || y < view.getTop() || y > view.getBottom()) {
                binding.titleToolbar.requestFocus()
                (this.getSystemService(
                    INPUT_METHOD_SERVICE
                ) as InputMethodManager).hideSoftInputFromWindow(
                    this.window.decorView.applicationWindowToken, 0
                )
            }
        }
        return super.dispatchTouchEvent(ev)
    }*/

}