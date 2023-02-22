package com.medtroniclabs.spice.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import com.medtroniclabs.spice.BuildConfig
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.databinding.ActivityFindHelpBinding
import com.medtroniclabs.spice.ui.landing.LandingActivity

class FindHelpActivity : BaseActivity() {
    private lateinit var binding: ActivityFindHelpBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityFindHelpBinding.inflate(layoutInflater)
        setMainContentView(
            binding.root,
            true,
            title = "Find Help",
            homeAndBackVisibility = Pair(true, true),
            callbackHome = {
                exitAlert()
            },
            callback = {
                backHandelFlow()
            }
        )
        initView()
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun initView() {
        loadURL()

        binding.refreshLayout.setOnRefreshListener {
            loadURL()
            binding.refreshLayout.isRefreshing = false
        }

        binding.webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                request?.url?.let { emailUri ->
                    if (emailUri.toString().startsWith("mailto")) {
                        try {
                            startActivity(Intent(Intent.ACTION_VIEW, emailUri))
                            return true
                        } catch (e: Exception) {
                            return false
                        }
                    } else {
                        binding.loadingProgress.visibility = View.VISIBLE
                        view?.loadUrl(emailUri.toString())
                    }
                }
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
            }

            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                binding.loadingProgress.visibility = View.GONE
            }
        }

        binding.webView.settings.javaScriptEnabled = true
        binding.webView.settings.setSupportZoom(true)
    }

    private val onBackPressedCallback: OnBackPressedCallback =
        object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                backHandelFlow()
            }
        }

    private fun backHandelFlow() {
        if (canGoBack())
            goBack()
        else
            exitAlert()
    }

    private fun exitAlert() {
        showAlertWith(
            getString(R.string.find_help_exit_message),
            positiveButtonName = getString(R.string.yes),
            isNegativeButtonNeed = true
        ) {
            if (it)
                startAsNewActivity(Intent(this@FindHelpActivity, LandingActivity::class.java))
        }
    }

    private fun loadURL() {
        binding.webView.loadUrl(BuildConfig.FIND_HELP)
        binding.loadingProgress.visibility = View.VISIBLE
    }

    private fun canGoBack(): Boolean {
        return binding.webView.canGoBack()
    }

    private fun goBack() {
        return binding.webView.goBack()
    }
}