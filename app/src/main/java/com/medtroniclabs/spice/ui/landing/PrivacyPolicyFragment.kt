package com.medtroniclabs.spice.ui.landing

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.webkit.WebViewClient
import com.medtroniclabs.spice.BuildConfig
import com.medtroniclabs.spice.databinding.FragmentPrivacyPolicyBinding
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams.Build_Type_Production
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams.Build_Type_Training
import com.medtroniclabs.spice.ui.BaseFragment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class PrivacyPolicyFragment : BaseFragment() {

    lateinit var binding: FragmentPrivacyPolicyBinding

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = FragmentPrivacyPolicyBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initView()
    }

    private fun initView() {
        val url = "${getBaseURL()}privacy-policy"
        loadURL(url)

        binding.refreshLayout.setOnRefreshListener {
            loadURL(url)
            binding.refreshLayout.isRefreshing = false
        }

        binding.webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                view.loadUrl(url)
                return false
            }

            override fun onPageFinished(view: WebView, url: String) {
                binding.CenterProgress.visibility = View.GONE
            }

            override fun onReceivedError(
                view: WebView?,
                errorCode: Int,
                description: String?,
                failingUrl: String?
            ) {
                // (activity as LandingActivity).showErrorDialogue(getString(R.string.no_internet_error),false,{})
            }
        }

        binding.webView.settings.javaScriptEnabled = true
        binding.webView.settings.setSupportZoom(true)
    }

    private fun getBaseURL(): String {
        return when(BuildConfig.FLAVOR){
            Build_Type_Production -> "https://ncd-training.labsplatform.com/"
            Build_Type_Training -> "https://spiceadmin.medtroniclabs.org"
            else -> "http://3.111.106.69/"
        }
    }

    private fun loadURL(url: String) {
        binding.webView.loadUrl(url)
        binding.CenterProgress.visibility = View.VISIBLE
    }

    fun canGoBack(): Boolean {
        return binding.webView.canGoBack()
    }

    fun goBack() {
        return binding.webView.goBack()
    }

}