package org.medtroniclabs.uhis.ui

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.BuildConfig
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.loadAsGif
import org.medtroniclabs.uhis.appextensions.resetImageView
import org.medtroniclabs.uhis.databinding.FragmentPrivacyPolicyBinding
import org.medtroniclabs.uhis.network.NetworkConstants.PRIVACY_POLICY
import org.medtroniclabs.uhis.ui.landing.viewmodel.LandingViewModel
import timber.log.Timber

@AndroidEntryPoint
class PrivacyPolicyFragment : BaseFragment<FragmentPrivacyPolicyBinding>() {
    private val viewModel: LandingViewModel by activityViewModels()

    override fun inflateBinding(
        inflater: LayoutInflater,
        container: ViewGroup?,
    ): FragmentPrivacyPolicyBinding = FragmentPrivacyPolicyBinding.inflate(inflater, container, false)

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?,
    ) {
        super.onViewCreated(view, savedInstanceState)
        initView()
    }

    private fun initView() {
        val url = "${getBaseURL()}${PRIVACY_POLICY}"
        loadURL(url)

        binding.refreshLayout.setOnRefreshListener {
            loadURL(url)
            binding.refreshLayout.isRefreshing = false
        }

        binding.webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                // Delivered as a posted main-Looper message, so it can arrive after
                // the fragment has detached; startActivity would then throw.
                if (!isAdded) return false
                request?.url?.let { emailUri ->
                    if (emailUri.toString().startsWith("mailto")) {
                        try {
                            startActivity(Intent(Intent.ACTION_VIEW, emailUri))
                            return true
                        } catch (e: Exception) {
                            return false
                        }
                    } else {
                        showLoading()
                        view?.loadUrl(emailUri.toString())
                    }
                }
                return false
            }

            override fun onPageStarted(
                view: WebView?,
                url: String?,
                favicon: Bitmap?,
            ) {
                super.onPageStarted(view, url, favicon)
            }

            override fun onPageFinished(
                view: WebView,
                url: String,
            ) {
                super.onPageFinished(view, url)
                hideLoading()
            }

            override fun onReceivedError(
                view: WebView?,
                errorCode: Int,
                description: String?,
                failingUrl: String?,
            ) {
                Timber.e("Error code: $errorCode Description: $description")
            }
        }

        binding.webView.settings.javaScriptEnabled = true
        binding.webView.settings.setSupportZoom(true)
        binding.webView.settings.domStorageEnabled = true
    }

    private fun getBaseURL(): String = BuildConfig.ADMIN_BASE_URL

    private fun loadURL(url: String) {
        binding.webView.loadUrl(url)
        showLoading()
    }

    fun canGoBack(): Boolean = binding.webView.canGoBack()

    fun goBack() = binding.webView.goBack()

    /**
     * Shows this fragment's own loader.
     *
     * No-ops once the view is gone: WebViewClient callbacks are delivered as posted
     * main-Looper messages, so they can arrive after [onDestroyView] has cleared
     * [binding], whose delegate throws once cleared.
     */
    override fun showLoading() {
        if (view == null) return
        binding.loadingProgress.visibility = View.VISIBLE
        binding.loaderImage.apply {
            loadAsGif(R.drawable.ic_rotating_uhis_logo)
        }
    }

    /**
     * Hides this fragment's own loader, with the same post-destroy guard as [showLoading].
     */
    override fun hideLoading() {
        if (view == null) return
        binding.loadingProgress.visibility = View.GONE
        binding.loaderImage.apply {
            resetImageView()
        }
    }

    /**
     * Stops the WebView and drops the fragment-capturing client before the view goes
     * away, so callbacks already queued on the main Looper land on a no-op client
     * instead of reaching back for a cleared [binding].
     *
     * Runs before super, which is where the base class clears the view-scoped binding.
     */
    override fun onDestroyView() {
        binding.webView.apply {
            stopLoading()
            webViewClient = WebViewClient()
        }
        super.onDestroyView()
    }

    override fun getUserJourney(): String = AnalyticsDefinedParams.PRIVACY_POLICY_SCREEN
}
