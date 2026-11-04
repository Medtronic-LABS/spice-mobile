package org.medtroniclabs.uhis.ui.boarding

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams.INITIAL_LOADING_SCREEN
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.AppConstants
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.databinding.ActivityResourceLoadingScreenBinding
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.boarding.viewmodel.ResourceLoadingViewModel
import org.medtroniclabs.uhis.ui.landing.LandingActivity

@AndroidEntryPoint
class ResourceLoadingScreen : BaseActivity() {
    private lateinit var binding: ActivityResourceLoadingScreenBinding
    private val viewModel: ResourceLoadingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResourceLoadingScreenBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        initView()
        attachObserver()
        setViewListener()
    }

    private fun initView() {
        viewModel.changeFacility = intent.getBooleanExtra(DefinedParams.changeFacility, false)
        // A logout keeps ISMETALOADED, so without this a kill mid-load would reopen on Landing
        // over half-deleted tables, as would an offline login. launchLandingScreen() sets it back.
        SecuredPreference.putBoolean(SecuredPreference.EnvironmentKey.ISMETALOADED.name, false)
        syncAndDownloadInitialData()
    }

    private fun syncAndDownloadInitialData() {
        val isDifferentLogin = intent.getBooleanExtra(AppConstants.IS_DIFFERENT_LOGIN, false)
        if (isDifferentLogin) {
            viewModel.syncOldUserData()
        } else {
            getMetaData()
        }
    }

    private fun attachObserver() {
        viewModel.syncProgressPercent.observe(this) { percent ->
            binding.progressSync.progress = percent
            binding.tvSyncPercent.text = getString(R.string.sync_progress_percent, percent)
        }

        viewModel.oldUserDataSync.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    binding.tvOfflineSyncMessage.gone()
                }

                ResourceState.SUCCESS -> {
                    SecuredPreference.remove(SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED.name)
                    getMetaData()
                }

                ResourceState.ERROR -> {
                    handleError()
                }
            }
        }

        viewModel.deviceDetailsLiveData.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                }

                ResourceState.SUCCESS -> {
                    viewModel.getMetaDataInformation()
                }

                ResourceState.ERROR -> {
                    handleError()
                }
            }
        }

        viewModel.metaDataCompleteLiveData.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    binding.tvOfflineSyncMessage.gone()
                }

                ResourceState.SUCCESS -> {
                    // Checked first, for every role, so nothing is fetched while the data is
                    // being corrected - not even the newly-added-village download.
                    if (viewModel.isResyncFrozen()) {
                        viewModel.holdForDataCorrection()
                    } else if (CommonUtils.isChw() || CommonUtils.isCHCP()) {
                        viewModel.downloadInitialDetails()
                    } else {
                        viewModel.markSyncProgressComplete()
                        launchLandingScreen()
                    }
                }

                ResourceState.ERROR -> {
                    handleError()
                }
            }
        }

        viewModel.householdsLiveData.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    binding.tvOfflineSyncMessage.gone()
                }

                ResourceState.SUCCESS -> {
                    launchLandingScreen()
                }

                ResourceState.ERROR -> {
                    handleError()
                }
            }
        }

        viewModel.dataCorrectionHoldLiveData.observe(this) {
            // handleError() clears ISLOGGEDIN/ISMETALOADED, so neither a relaunch nor an offline
            // login reaches Landing; the release revokes the session, and the next retry's 401
            // leads to the login that lifts the hold.
            handleError()
            // Nothing is downloading during the hold, so the progress would read as stuck at 0%.
            setDownloadProgressVisible(false)
            binding.tvOfflineSyncMessage.text = getString(R.string.data_correction_in_progress)
            binding.tvOfflineSyncMessage.visible()
        }

        viewModel.ncdFollowUpLiveData.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    binding.tvOfflineSyncMessage.gone()
                }

                ResourceState.SUCCESS -> {
                    launchLandingScreen()
                }

                ResourceState.ERROR -> {
                    handleError()
                }
            }
        }
    }

    private fun handleError() {
        viewModel.syncProgressPercent.value = 0
        SecuredPreference.putBoolean(
            SecuredPreference.EnvironmentKey.ISMETALOADED.name,
            false,
        )
        SecuredPreference.putBoolean(
            SecuredPreference.EnvironmentKey.ISLOGGEDIN.name,
            false,
        )
        binding.actionButton.visibility = View.VISIBLE
    }

    private fun setViewListener() {
        binding.actionButton.safeClickListener {
            binding.actionButton.visibility = View.GONE
            setDownloadProgressVisible(true)
            getMetaData()
        }
    }

    /**
     * Shows or hides the download title, progress bar and percent together.
     */
    private fun setDownloadProgressVisible(isVisible: Boolean) {
        listOf(binding.tvDownloadStatus, binding.progressSync, binding.tvSyncPercent).forEach {
            if (isVisible) it.visible() else it.gone()
        }
    }

    private fun getMetaData() {
        if (viewModel.changeFacility) {
            viewModel.updateDeviceDetails(this)
        } else {
            viewModel.getMetaDataInformation()
        }
    }

    private fun launchLandingScreen() {
        SecuredPreference.putBoolean(
            SecuredPreference.EnvironmentKey.ISLOGGEDIN.name,
            true,
        )
        SecuredPreference.putBoolean(
            SecuredPreference.EnvironmentKey.ISMETALOADED.name,
            true,
        )
        startActivity(Intent(this, LandingActivity::class.java))
        finish()
    }

    // Transient splash/loading screen — no analytics journey constant needed.
    override fun getUserJourney(): String = INITIAL_LOADING_SCREEN
}
