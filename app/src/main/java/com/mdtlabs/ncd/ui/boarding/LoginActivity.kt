package com.mdtlabs.ncd.ui.boarding

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.Validator
import com.mdtlabs.ncd.databinding.ActivityLoginBinding
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.boarding.viewmodel.LoginViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoginActivity : BaseActivity(), View.OnClickListener {

    private lateinit var binding: ActivityLoginBinding

    private val viewModel: LoginViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        setListeners()
        attachObserver()
    }

    private fun attachObserver() {
        viewModel.loginResponse.observe(this, { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    startAsNewActivity(
                        Intent(
                            this@LoginActivity,
                            ResourceLoadingScreen::class.java
                        )
                    )
                }

                ResourceState.ERROR -> {
                    hideLoading()
                }
            }
        })
    }

    /**
     * method to attach listener to view
     */
    private fun setListeners() {
        binding.btnLogin.setOnClickListener(this)
    }

    /**
     * listener for view on click events
     * @param view respected view clicked
     */
    override fun onClick(view: View) {
        when (view.id) {
            R.id.btnLogin -> {
                validateLoginInputs()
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
                password.toString()
            )
        }
    }
}