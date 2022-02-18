package com.mdtlabs.ncd.ui

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.custom.GeneralErrorDialog
import com.mdtlabs.ncd.databinding.ActivityBaseBinding
import com.mdtlabs.ncd.network.utils.ConnectivityManager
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBaseBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setListener()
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
        binding.baseFlContent.addView(view)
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

    fun setTitle(title: String){
        binding.titleToolbar.text = title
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

}