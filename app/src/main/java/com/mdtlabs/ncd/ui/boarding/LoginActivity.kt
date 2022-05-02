package com.mdtlabs.ncd.ui.boarding

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.appextensions.hideKeyboard
import com.mdtlabs.ncd.appextensions.markMandatory
import com.mdtlabs.ncd.common.DeviceInformation.getDeviceDetails
import com.mdtlabs.ncd.common.Validator
import com.mdtlabs.ncd.databinding.ActivityLoginBinding
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.boarding.viewmodel.LoginViewModel
import com.mdtlabs.ncd.ui.landing.LandingActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoginActivity : BaseActivity(), View.OnClickListener {

    private lateinit var binding: ActivityLoginBinding

    private val viewModel: LoginViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        initView()
        setListeners()
        attachObserver()
        disableCopyPaste()
    }

    private fun disableCopyPaste() {
        binding.password.isLongClickable = false
        binding.userName.isLongClickable = false
        binding.tlUserName.isLongClickable = false
        binding.passwordLayout.isLongClickable = false

        binding.password.customSelectionActionModeCallback = object : android.view.ActionMode.Callback {
            override fun onActionItemClicked(p0: android.view.ActionMode?, p1: MenuItem?): Boolean {
                return false
            }

            override fun onCreateActionMode(p0: android.view.ActionMode?, p1: Menu?): Boolean {
                return false
            }

            override fun onPrepareActionMode(p0: android.view.ActionMode?, p1: Menu?): Boolean {
                return false
            }

            override fun onDestroyActionMode(p0: android.view.ActionMode?) {
            }
        }
        binding.userName.customSelectionActionModeCallback = object : android.view.ActionMode.Callback {
            override fun onActionItemClicked(p0: android.view.ActionMode?, p1: MenuItem?): Boolean {
                return false
            }

            override fun onCreateActionMode(p0: android.view.ActionMode?, p1: Menu?): Boolean {
                return false
            }

            override fun onPrepareActionMode(p0: android.view.ActionMode?, p1: Menu?): Boolean {
                return false
            }

            override fun onDestroyActionMode(p0: android.view.ActionMode?) {
            }
        }
    }

    private fun initView() {
        binding.tvUserNameLabel.markMandatory()
        binding.tvPasswordLabel.markMandatory()
    }

    private fun attachObserver() {
        viewModel.loginResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    binding.errorCardMessage.visibility = View.GONE
                    showLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    binding.errorCardMessage.visibility = View.GONE
                    handleLoginSuccess()
                }

                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState.message?.let {
                        binding.errorCardMessage.visibility = View.VISIBLE
                        binding.tvErrorMessage.text = it
                    }
                }
            }
        }

        viewModel.noInternetResponse.observe(this) { internetCheck ->
            if (internetCheck) {
                showErrorDialogue(
                    message = getString(R.string.offline_login_message),
                    isNegativeButtonNeed = true
                ) { buttonState ->
                    if (buttonState) {
                        handleOfflineLoginSuccess()
                    }
                }
            }
        }
    }

    private fun handleOfflineLoginSuccess() {
        startAsNewActivity(
            Intent(
                this@LoginActivity,
                LandingActivity::class.java
            )
        )
    }

    private fun handleLoginSuccess() {
        startAsNewActivity(
            Intent(
                this@LoginActivity,
                ResourceLoadingScreen::class.java
            )
        )
    }

    /**
     * attach listener to view
     */
    private fun setListeners() {
        binding.btnLogin.setOnClickListener(this)
        binding.tvForgotPassword.setOnClickListener(this)
        binding.ivClose.setOnClickListener(this)
    }

    /**
     * listener for view on click events
     * @param view respected view clicked
     */
    override fun onClick(view: View) {
        when (view.id) {
            R.id.btnLogin -> {
                hideKeyboard(view)
                validateLoginInputs()
            }
            R.id.tvForgotPassword -> {
                startActivity(
                    Intent(
                        this@LoginActivity,
                        ForgotPasswordActivity::class.java
                    )
                )
            }

            R.id.ivClose -> {
                binding.errorCardMessage.visibility = View.GONE
            }
        }
    }

    /**
     * method to validate the user inputs
     * show appropriate message
     */
    private fun validateLoginInputs() {
        val userName = binding.userName.text
        val password = binding.password.text
        if (userName.isNullOrEmpty()) {
            binding.tvUserEmailError.visibility = View.VISIBLE
            binding.tvUserEmailError.text = getString(R.string.email_cannot_be_empty)
        } else if (!Validator.isEmailValid(userName.toString())) {
            binding.tvUserEmailError.visibility = View.VISIBLE
            binding.tvUserEmailError.text = getString(R.string.email_invalid)
        } else if (password.isNullOrEmpty()) {
            binding.tvUserEmailError.visibility = View.GONE
            binding.tvUserPasswordError.visibility = View.VISIBLE
            binding.tvUserPasswordError.text = getString(R.string.password_cannot_be_empty)
        } else {
            binding.tvUserEmailError.visibility = View.GONE
            binding.tvUserPasswordError.visibility = View.GONE
            viewModel.doLogin(
                userName.toString(),
                password.toString(),
                getDeviceDetails(this)
            )
        }
    }

}