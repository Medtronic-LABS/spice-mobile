package org.medtroniclabs.uhis.ui.landing

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.GravityCompat
import androidx.core.view.forEach
import androidx.core.view.isNotEmpty
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.google.android.material.navigation.NavigationView
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.requestAppUpdateInfo
import com.google.firebase.crashlytics.FirebaseCrashlytics
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.medtroniclabs.uhis.BuildConfig
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.model.AppAnalyticDetail
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsUtils
import org.medtroniclabs.uhis.appextensions.WORKER_UNIQUE_NAME
import org.medtroniclabs.uhis.appextensions.cancelAllWorker
import org.medtroniclabs.uhis.appextensions.collectOnLifecycle
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.isVisible
import org.medtroniclabs.uhis.appextensions.openPlayStore
import org.medtroniclabs.uhis.appextensions.setError
import org.medtroniclabs.uhis.appextensions.startBackgroundOfflineSync
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.AnalyticsInputDataFactory
import org.medtroniclabs.uhis.common.ApiManager
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.DefinedParams
import org.medtroniclabs.uhis.common.DefinedParams.REFRESH_FRAGMENT
import org.medtroniclabs.uhis.common.DeviceSystemInfoUtils
import org.medtroniclabs.uhis.common.GeneralErrorDialog
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.ncd.NCDSupportRequest
import org.medtroniclabs.uhis.databinding.ActivityLandingBinding
import org.medtroniclabs.uhis.db.SqlCipherLibraryLoader
import org.medtroniclabs.uhis.formgeneration.extension.safeClickListener
import org.medtroniclabs.uhis.model.CultureLocaleModel
import org.medtroniclabs.uhis.network.DeviceInformation
import org.medtroniclabs.uhis.network.resource.ResourceState
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.PrivacyPolicyFragment
import org.medtroniclabs.uhis.ui.boarding.LoginActivity
import org.medtroniclabs.uhis.ui.dialog.LanguagePreferenceDialog
import org.medtroniclabs.uhis.ui.dialog.NCDSupportDialogFragment
import org.medtroniclabs.uhis.ui.dialog.NCDSupportDialogListener
import org.medtroniclabs.uhis.ui.home.HomeScreenFragment
import org.medtroniclabs.uhis.ui.landing.viewmodel.LandingViewModel
import org.medtroniclabs.uhis.ui.landing.viewmodel.LanguagePreferenceViewModel
import org.medtroniclabs.uhis.ui.services.ServicesActivity
import org.medtroniclabs.uhis.ui.startup.SqlCipherRecoveryActivity
import org.medtroniclabs.uhis.ui.support.SupportDataProgressDialogFragment
import org.medtroniclabs.uhis.ui.support.SupportDataState
import org.medtroniclabs.uhis.ui.support.SupportDataViewModel
import java.util.UUID
import javax.inject.Inject
import kotlin.system.exitProcess
import kotlin.time.Duration.Companion.milliseconds

@AndroidEntryPoint
class LandingActivity :
    BaseActivity(),
    NavigationView.OnNavigationItemSelectedListener,
    DrawerLayout.DrawerListener,
    View.OnClickListener,
    OnDialogDismissListener,
    NCDSupportDialogListener {
    lateinit var binding: ActivityLandingBinding

    private val viewModel: LandingViewModel by viewModels()
    private val languageViewModel: LanguagePreferenceViewModel by viewModels()
    private val supportDataViewModel: SupportDataViewModel by viewModels()

    @Inject
    lateinit var appUpdateManager: AppUpdateManager

    @Inject
    lateinit var analyticsInputDataFactory: AnalyticsInputDataFactory

    /**
     * Held true while the app-version check is in flight so the splash blocks navigation
     * (immediate updates root themselves on this activity, so we can't let the user wander
     * off to another activity mid-check). Flipped to false as soon as the check completes
     * or times out.
     */
    @Volatile
    private var keepSplashOnScreen = true

    private val appUpdateLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            // Immediate updates must succeed; treat anything other than RESULT_OK as enforcement.
            if (result.resultCode != RESULT_OK) {
                finishAffinity()
                exitProcess(0)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        // Splash stays up while the backend app-version check is in flight; this blocks the
        // user from navigating into another activity before we decide whether to force-update.
        splashScreen.setKeepOnScreenCondition { keepSplashOnScreen }

        super.onCreate(savedInstanceState)

        // Verify the native dependency before touching a database-backed ViewModel. If an AAB
        // update left the matching ABI split unavailable, show a database-independent recovery
        // screen instead of crashing during Hilt's Room database construction.
        val sqlCipherLoad = SqlCipherLibraryLoader.load()
        if (sqlCipherLoad.isFailure) {
            val error = sqlCipherLoad.exceptionOrNull()
            FirebaseCrashlytics.getInstance().apply {
                setCustomKey("sqlcipher_supported_abis", Build.SUPPORTED_ABIS.joinToString())
                setCustomKey("sqlcipher_recovery_screen", true)
                error?.let(::recordException)
            }
            keepSplashOnScreen = false
            startActivity(SqlCipherRecoveryActivity.createIntent(this, intent))
            finish()
            return
        }

        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)

        // Promote any assessments left in Draft status by a killed/crashed session,
        // so that the subsequent flows pick this up and get it synced.
        viewModel.promoteDraftAssessmentsToNotSynced()

        val isLoggedIn =
            SecuredPreference.getBoolean(SecuredPreference.EnvironmentKey.ISLOGGEDIN.name) ||
                SecuredPreference.getBoolean(
                    SecuredPreference.EnvironmentKey.ISOFFLINELOGIN.name,
                )
        val isMetaLoaded =
            SecuredPreference.getBoolean(SecuredPreference.EnvironmentKey.ISMETALOADED.name)

        // A session logged in with an id other than this device's current one (e.g. the random
        // UUID stored before UHIS-3230) is logged out the same way as a manual logout, so the
        // next login stores the current id and sends it to the backend. Saved credentials and
        // unsynced data are kept. Checked here, before any screen is shown, so it takes effect on
        // the first launch after the update; sessions that aren't logged in skip it and fall
        // through to the login redirect below.
        if (isLoggedIn && isMetaLoaded && SecuredPreference.getDeviceId() != DeviceInformation.resolveDeviceId(this)) {
            SecuredPreference.logout(isNetworkAvailable = false)
            keepSplashOnScreen = false
            finishLogout()
            return
        }

        if (!(isLoggedIn && isMetaLoaded)) {
            startActivity(Intent(this, LoginActivity::class.java))
            keepSplashOnScreen = false
            finish()
            return
        }

        // Initiate schedule worker
        startSyncWorker()

        binding = ActivityLandingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // Since landing activity is setting content with setContentView,
        // applying insets separately for this screen only
        CommonUtils.applyInsets(
            this,
            binding.root,
            binding.fakeStatusBar,
            binding.fakeNavBar,
            false,
        )
        initializeDrawerView()
        initializeHomeViews()
        updateSideBarFooter()
        schedulePeriodicUploadWork(this)
        onClickUploadLog()
        attachObserver()
        runAppVersionCheck()
        // Deeplink for directly goes to Search patient
        patientSearchDeepLink()
    }

    private fun attachObserver() {
        supportDataViewModel.state.collectOnLifecycle(this) { onSupportDataState(it) }
        viewModel.patientUpdateResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showHideList(false)
                }

                ResourceState.ERROR -> {
                    showHideList(true)
                }

                ResourceState.SUCCESS -> {
                    showHideList(true)
                    binding.drawerLayout.closeDrawer(binding.navNotificationView)
                    resourceState.data?.let {
                        val generalErrorDialog =
                            GeneralErrorDialog.newInstance(
                                if (viewModel.isSupport) {
                                    getString(R.string.alert)
                                } else {
                                    getString(R.string.transfer)
                                },
                                callback = {
                                    viewModel.patientUpdateResponse.setError(message = null)
                                    val dialog = supportFragmentManager.findFragmentByTag(
                                        GeneralErrorDialog.TAG,
                                    ) as? GeneralErrorDialog
                                    dialog?.dismiss()
                                },
                                this,
                                false,
                                okayButton = getString(R.string.ok),
                                messageBtnData = Pair(it, true),
                            )
                        val errorFragment = supportFragmentManager.findFragmentByTag(
                            GeneralErrorDialog.TAG,
                        )
                        if (errorFragment == null) {
                            generalErrorDialog.show(supportFragmentManager, GeneralErrorDialog.TAG)
                        }
                    }
                }
            }
        }
        viewModel.supportResponseLiveData.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }

                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let {
                        val generalErrorDialog =
                            GeneralErrorDialog.newInstance(
                                getString(R.string.alert),
                                callback = {},
                                this,
                                false,
                                okayButton = getString(R.string.ok),
                                messageBtnData = Pair(it, true),
                            )
                        val errorFragment = supportFragmentManager.findFragmentByTag(
                            GeneralErrorDialog.TAG,
                        )
                        if (errorFragment == null) {
                            generalErrorDialog.show(supportFragmentManager, GeneralErrorDialog.TAG)
                        }
                    }
                }

                ResourceState.ERROR -> {
                    hideLoading()
                    resourceState.message?.let {
                        val generalErrorDialog =
                            GeneralErrorDialog.newInstance(
                                getString(R.string.alert),
                                callback = {},
                                this,
                                false,
                                okayButton = getString(R.string.ok),
                                messageBtnData = Pair(it, true),
                            )
                        val errorFragment = supportFragmentManager.findFragmentByTag(
                            GeneralErrorDialog.TAG,
                        )
                        if (errorFragment == null) {
                            generalErrorDialog.show(supportFragmentManager, GeneralErrorDialog.TAG)
                        }
                    }
                }
            }
        }

        /*
         * Observes the language selected from LanguagePreferenceDialog.
         * Displays the re-login confirmation dialog before initiating
         * the locale update request.
         */
        languageViewModel.selectedCultureForConfirmation.observe(this) { culture ->
            culture ?: return@observe

            languageViewModel.setSelectedCultureForConfirmation(null)

            showErrorDialogue(
                message = getString(R.string.language_change_alert),
                isNegativeButtonNeed = true,
                cancelBtnName = getString(R.string.no),
                positiveButtonName = getString(R.string.yes),
            ) { isPositive ->
                if (isPositive) {
                    languageViewModel.cultureLocaleUpdate(
                        CultureLocaleModel(
                            SecuredPreference.getUserId(),
                            culture,
                        ),
                    )
                }
            }
        }

        /*
         * Updates the local language preference only after the
         * locale update API succeeds, then logs out the user so
         * the new language is applied on the next login.
         */
        languageViewModel.cultureUpdateResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }

                ResourceState.SUCCESS -> {
                    hideLoading()
                    if (SecuredPreference.logout()) {
                        cancelAllWorker()
                        startActivity(Intent(this@LandingActivity, LoginActivity::class.java))
                        finish()
                        AppAnalyticDetail.sessionId = UUID.randomUUID().toString()
                    }
                }

                ResourceState.ERROR -> {
                    hideLoading()
                }
            }
        }
    }

    private fun showHideList(status: Boolean) {
        if (status) {
            binding.CenterProgress.gone()
            binding.rvOutgoingList.visible()
            binding.rvOutgoingList.visible()
        } else {
            binding.CenterProgress.visible()
            binding.rvOutgoingList.gone()
            binding.rvInformationList.gone()
        }
    }

    private fun onClickUploadLog() {
        if (viewModel.isNonProdEnv()) {
            binding.uploadLog.setOnClickListener {
                viewModel.launch {
                    val hasLogs = viewModel.analyticsRepository.getAllAnalytics().isNotEmpty()
                    withContext(Dispatchers.Main) {
                        if (hasLogs) {
                            AnalyticsUtils.enqueueOneTimeUploadWork(
                                this@LandingActivity,
                                analyticsInputDataFactory.build(),
                                immediate = true,
                            )
                        }
                        Toast
                            .makeText(
                                this@LandingActivity,
                                if (hasLogs) R.string.analytics_upload_log_started else R.string.analytics_upload_log_empty,
                                Toast.LENGTH_SHORT,
                            ).show()
                    }
                }
            }
        } else {
            binding.uploadLog.gone()
        }
    }

    private val onBackPressedCallback: OnBackPressedCallback =
        object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                backHandelFlow()
            }
        }

    private fun backHandelFlow() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            val currentFragment: Fragment? =
                supportFragmentManager.findFragmentById(R.id.fragmentContainerView)
            if (currentFragment is PrivacyPolicyFragment) {
                if (currentFragment.canGoBack()) {
                    currentFragment.goBack()
                } else {
                    onNavigationItemSelected(binding.navView.menu.findItem(R.id.home))
                }
            } else {
                finish()
            }
        }
    }

    /**
     * method to initialize home view toolbar and views
     */
    private fun initializeHomeViews() {
        binding.appBarMain.ivNotification.safeClickListener(this)
        binding.appBarMain.tvNotificationCount.safeClickListener(this)

        binding.drawerLayout.setDrawerLockMode(
            DrawerLayout.LOCK_MODE_LOCKED_CLOSED,
            GravityCompat.END,
        )
        binding.appBarMain.ivNotification.gone()
        binding.ivClose.safeClickListener(this)
    }

    private fun startSyncWorker() {
        if (CommonUtils.offlineUsers()) {
            startBackgroundOfflineSync()
            checkBGSyncStatus()
        }
    }

    private fun initializeDrawerView() {
        val menu: Menu = binding.navView.menu
        val offlineSyncMenuItem: MenuItem? = menu.findItem(R.id.offline_sync)
        if (!CommonUtils.isChw() && !CommonUtils.isCHCP() && offlineSyncMenuItem != null) {
            menu.removeItem(offlineSyncMenuItem.itemId)
        }

        if (CommonUtils.isFoPoOrChcp() || CommonUtils.isHealthEducator() || CommonUtils.isNurse() || CommonUtils.isTeleCounselor()) {
            menu.findItem(R.id.external_member)?.let { menu.removeItem(it.itemId) }
        }

        onNavigationItemSelected(binding.navView.menu.findItem(R.id.home))
        val toolBar = binding.appBarMain.toolbar
        val toggle = ActionBarDrawerToggle(
            this,
            binding.drawerLayout,
            toolBar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close,
        )
        binding.drawerLayout.addDrawerListener(toggle)
        binding.drawerLayout.addDrawerListener(this)
        toggle.syncState()
        binding.navView.setNavigationItemSelectedListener(this)
        binding.drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED, GravityCompat.END)
    }

    private fun updateSideBarFooter() {
        binding.appBarBottom.tvAppVersion.text = this.getString(
            R.string.firstname_lastname,
            getString(R.string.app_version),
            getBuildVersion(),
        )
        val deviceId = SecuredPreference.getDeviceId().orEmpty()
        binding.appBarBottom.tvDeviceId.text = this.getString(
            R.string.firstname_lastname,
            getString(R.string.device_id),
            deviceId,
        )
        binding.appBarBottom.tvDeviceId.setOnLongClickListener {
            CommonUtils.copyToClipboard(this, getString(R.string.device_id), deviceId, getString(R.string.device_id_copied))
            true
        }
    }

    private fun getBuildVersion(): String {
        val index = BuildConfig.VERSION_NAME.indexOf('-')
        return if (index != -1) {
            BuildConfig.VERSION_NAME.substring(0, index)
        } else {
            BuildConfig.VERSION_NAME
        }
    }

    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.logout -> {
                if (ApiManager.isLoading.value) {
                    Toast.makeText(this, getString(R.string.please_wait_until_current_operation_completes), Toast.LENGTH_SHORT).show()

                    Handler(Looper.getMainLooper()).postDelayed({
                        val homeMenuItem = binding.navView.menu.findItem(R.id.home)
                        selectNavigationMenu(homeMenuItem)
                    }, 200)
                } else {
                    if (binding.appBarMain.includeMainContent.syncingHolder
                            .isVisible()
                    ) {
                        showSyncInProgressWarning()
                        return true
                    } else {
                        showLogoutDialogFlow()
                    }
                }
            }

            R.id.profile -> {
                binding.drawerLayout.closeDrawer(GravityCompat.START)
                val profileDialogFragment =
                    supportFragmentManager.findFragmentByTag(ProfileDialogFragment.TAG)
                profileDialogFragment ?: ProfileDialogFragment
                    .newInstance()
                    .show(supportFragmentManager, ProfileDialogFragment.TAG)
                return true
            }

            R.id.offline_sync -> {
                goToOfflineSyncPage()
                return true
            }

            R.id.privacy_policy -> {
                binding.drawerLayout.closeDrawer(GravityCompat.START)
                if (connectivityManager.isNetworkAvailable()) {
                    setToolbarTitle(getString(R.string.privacy_policy))
                    supportFragmentManager
                        .beginTransaction()
                        .replace(
                            R.id.fragmentContainerView,
                            PrivacyPolicyFragment(),
                            PrivacyPolicyFragment::class.simpleName,
                        ).commit()
                } else {
                    showErrorDialogue(
                        getString(R.string.error),
                        getString(R.string.no_internet_error),
                        false,
                    ) {}
                }
            }

            /*
             * Opens the language selection dialog.
             * Language update is handled after user confirmation.
             */
            R.id.switch_language -> {
                binding.drawerLayout.closeDrawer(GravityCompat.START)

                LanguagePreferenceDialog
                    .newInstance()
                    .show(supportFragmentManager, LanguagePreferenceDialog.TAG)

                return true
            }

            R.id.external_member -> {
                binding.drawerLayout.closeDrawer(GravityCompat.START)
                val intent = Intent(this, ServicesActivity::class.java)
                intent.putExtra(ServicesActivity.IS_EXTERNAL_MEMBER, true)
                startActivity(intent)
                return true
            }

            R.id.support -> {
                launchSupportDialogFragment()
                return true
            }
        }
        selectNavigationMenu(item)
        displayScreen(item.itemId)
        binding.drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }

    /**
     * Shows the support request step for [state]: progress while preparing or
     * uploading, then the result or retry dialog.
     */
    private fun onSupportDataState(state: SupportDataState) {
        if (state is SupportDataState.Preparing || state is SupportDataState.Uploading) {
            if (supportFragmentManager.findFragmentByTag(SupportDataProgressDialogFragment.TAG) == null) {
                // Now, not queued: the next state can be collected before a queued show runs, and
                // would then not find this dialog to dismiss, or show a second one.
                SupportDataProgressDialogFragment.newInstance().showNow(supportFragmentManager, SupportDataProgressDialogFragment.TAG)
            }
            return
        }
        (supportFragmentManager.findFragmentByTag(SupportDataProgressDialogFragment.TAG) as? SupportDataProgressDialogFragment)
            ?.dismissAllowingStateLoss()
        when (state) {
            is SupportDataState.Sent -> {
                supportDataViewModel.onResultShown()
                showErrorDialogue(
                    title = getString(R.string.support),
                    message = state.ticketRef?.let { getString(R.string.support_data_sent, it) }
                        ?: getString(R.string.support_data_sent_no_ref),
                ) {}
            }

            is SupportDataState.UploadFailed -> {
                showErrorDialogue(
                    title = getString(R.string.support),
                    message = state.message ?: getString(R.string.support_data_upload_failed),
                    isNegativeButtonNeed = true,
                    positiveButtonName = getString(R.string.retry),
                ) { isPositive ->
                    if (isPositive) supportDataViewModel.retry() else supportDataViewModel.discard()
                }
            }

            SupportDataState.PrepareFailed -> {
                supportDataViewModel.onResultShown()
                showErrorDialogue(
                    title = getString(R.string.support),
                    message = getString(R.string.support_data_prepare_failed),
                ) {}
            }

            SupportDataState.AppDataTooLarge -> {
                showErrorDialogue(
                    title = getString(R.string.support),
                    message = getString(R.string.support_data_too_large),
                    isNegativeButtonNeed = true,
                    positiveButtonName = getString(R.string.send),
                ) { isPositive ->
                    if (isPositive) supportDataViewModel.sendWithoutAppData() else supportDataViewModel.discard()
                }
            }

            else -> {
            }
        }
    }

    private fun launchSupportDialogFragment() {
        binding.drawerLayout.closeDrawer(GravityCompat.START)
        val supportDialogFragment =
            supportFragmentManager.findFragmentByTag(NCDSupportDialogFragment.TAG)
        supportDialogFragment ?: NCDSupportDialogFragment.newInstance().show(
            supportFragmentManager,
            NCDSupportDialogFragment.TAG,
        )
    }

    private fun goToOfflineSyncPage() {
        if (binding.appBarMain.includeMainContent.syncingHolder
                .isVisible()
        ) {
            showSyncInProgressWarning()
        } else {
            startActivity(Intent(this, OfflineSyncActivity::class.java))
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        }
    }

    private fun showSyncInProgressWarning() {
        showErrorDialogue(
            getString(R.string.alert),
            getString(R.string.background_sync_in_progress),
            isNegativeButtonNeed = false,
        ) {}
    }

    private fun displayScreen(id: Int) {
        when (id) {
            R.id.home -> {
                handleNavigation()
            }
        }
    }

    private fun setToolbarTitle(
        title: String,
        textSizeRes: Int = R.dimen._16ssp,
    ) {
        binding.appBarMain.tvTitle.apply {
            text = title
            setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                resources.getDimension(textSizeRes),
            )
        }
    }

    @SuppressLint("SourceLockedOrientationActivity")
    private fun handleNavigation(isDeepLink: Boolean = false) {
        setToolbarTitle(getString(R.string.home_title), R.dimen._20ssp)
        if (CommonUtils.isChw()) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        val bundle = Bundle().apply {
            putBoolean(DefinedParams.IS_DEEP_LINK, isDeepLink)
        }
        replaceFragmentInId<HomeScreenFragment>(
            R.id.fragmentContainerView,
            bundle = bundle,
            tag = HomeScreenFragment.TAG,
        )
    }

    private fun selectNavigationMenu(item: MenuItem) {
        if (binding.navView.menu.isNotEmpty()) {
            binding.navView.menu.forEach { menuItem ->
                menuItem.isChecked = (menuItem.itemId == item.itemId)
            }
        }
    }

    override fun onDrawerSlide(
        drawerView: View,
        slideOffset: Float,
    ) {
    }

    override fun onDrawerOpened(drawerView: View) {
        when (drawerView.id) {
            R.id.nav_notification_view -> {
            }
        }
    }

    override fun onDrawerClosed(drawerView: View) {
        when (drawerView.id) {
            R.id.nav_notification_view -> {
            }
        }
    }

    override fun onDrawerStateChanged(newState: Int) {
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.ivNotification, R.id.tvNotificationCount -> {
                binding.drawerLayout.openDrawer(binding.navNotificationView)
            }

            R.id.ivClose -> {
                binding.drawerLayout.closeDrawer(binding.navNotificationView)
            }
        }
    }

    override fun onDialogDismissListener(isFinish: Boolean) {
        val homeMenuItem = binding.navView.menu.findItem(R.id.home)
        onNavigationItemSelected(homeMenuItem)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val refreshFragment =
            intent.getBooleanExtra(REFRESH_FRAGMENT, false)
        if (refreshFragment) {
            // PatientSearchFragment is the home only for community role-based users.
            // FO/PO/CHCP are community but not role-based, so route them the same way
            // handleNavigation() does (HomeScreenFragment) to keep the home icon consistent.
            supportFragmentManager.fragments.forEach { fragment ->
                supportFragmentManager.beginTransaction().remove(fragment).commit()
            }
            handleNavigation()
        }
    }

    private fun checkBGSyncStatus() {
        val workManager = WorkManager.getInstance(this)
        workManager.getWorkInfosForUniqueWorkLiveData(WORKER_UNIQUE_NAME).observe(this) {
            if (!it.isNullOrEmpty() && it[0].state == WorkInfo.State.RUNNING) {
                binding.appBarMain.includeMainContent.syncingHolder
                    .visible()
            } else {
                binding.appBarMain.includeMainContent.syncingHolder
                    .gone()
            }
        }
    }

    private fun schedulePeriodicUploadWork(context: Context) {
        AnalyticsUtils.schedulePeriodicUploadWork(context, analyticsInputDataFactory.build())
    }

    override fun onResume() {
        super.onResume()
        resumeInProgressAppUpdateIfAny()
        viewModel.refreshConfigIfVersionChanged()
    }

    // Individual fragments handle their own journey
    override fun getUserJourney(): String? = null

    /**
     * Sequential entry point for the in-app update flow. The splash screen is held over the
     * UI while this runs so the user cannot navigate into another activity mid-check (an
     * immediate update is rooted on this activity and cancelling it does [exitProcess]).
     *
     * Flow:
     *   1. Ask the backend whether this build is still allowed.
     *   2. Dismiss the splash.
     *   3. If an update is required, show a single modal dialog using the message returned
     *      by the API. The dialog is the only way the user can proceed.
     *   4. On the user accepting, route to Play Core's immediate update if available,
     *      otherwise open the Play Store URL.
     *
     * Failures (no network, timeout, HTTP error) are non-fatal: we dismiss the splash and let
     * the user continue.
     */
    private fun runAppVersionCheck() {
        lifecycleScope.launch {
            val result = withTimeoutOrNull(APP_VERSION_CHECK_TIMEOUT_MS.milliseconds) {
                viewModel.checkAppVersion()
            }
            keepSplashOnScreen = false
            if (result?.state == ResourceState.SUCCESS && result.optionalData == true) {
                showAppUpdateRequiredDialog(result.data)
            } else {
                showLowStorageWarningIfNeeded()
            }
        }
    }

    /**
     * Shows the low-storage warning once after login, and again after the app is killed and opened.
     * Moving around the app and coming back to home does not show it again.
     * Later closes it. Manage storage opens the device storage screen. The user can keep using the app either way.
     */
    private fun showLowStorageWarningIfNeeded() {
        if (lowStorageWarningShownThisProcess) return
        lowStorageWarningShownThisProcess = true
        showLowStorageDialog()
    }

    /**
     * Shows the warning when free space is under 200 MB and this dialog is not already open.
     */
    private fun showLowStorageDialog() {
        if (!DeviceSystemInfoUtils.isFreeStorageBelowRequired()) return
        if (supportFragmentManager.findFragmentByTag(GeneralErrorDialog.TAG) != null) return
        showErrorDialogue(
            title = getString(R.string.low_storage_title),
            message = getString(R.string.low_storage_message),
            isNegativeButtonNeed = true,
            positiveButtonName = getString(R.string.manage_storage),
            cancelBtnName = getString(R.string.later),
        ) { openStorage ->
            if (openStorage) {
                openDeviceStorageSettings()
            }
        }
    }

    /**
     * Opens the device storage screen so the user can free space. Falls back to the main settings screen.
     */
    private fun openDeviceStorageSettings() {
        try {
            startActivity(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    /**
     * Shows a single non-cancellable dialog with the message returned by the [app-version]
     * API. The dialog is the entry point for both the Play Core in-app update and the
     * Play Store URL fallback - the user cannot reach the rest of the app without acting on
     * it (the same enforcement pattern used in [LoginActivity]).
     */
    private fun showAppUpdateRequiredDialog(serverMessage: String?) {
        showErrorDialogue(
            title = getString(R.string.alert),
            message = serverMessage ?: getString(R.string.please_update_the_app),
            positiveButtonName = getString(R.string.open_play_store),
        ) { status ->
            if (status) {
                lifecycleScope.launch { startImmediateUpdateOrFallback() }
            }
        }
    }

    /**
     * Starts app update flow using play core API if possible
     * Otherwise open play store with app package.
     */
    private suspend fun startImmediateUpdateOrFallback() {
        val info = runCatching { appUpdateManager.requestAppUpdateInfo() }.getOrNull()
        val canImmediate =
            info != null &&
                info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
        if (canImmediate) {
            appUpdateManager.startUpdateFlowForResult(
                info,
                appUpdateLauncher,
                AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build(),
            )
        } else {
            openPlayStoreUrl()
        }
    }

    /**
     * Unable to trigger update using play core API, ask user to manually update using play store.
     */
    private fun openPlayStoreUrl() {
        val opened = openPlayStore()
        if (!opened) {
            showErrorDialogue(message = getString(R.string.please_check_if_play_store_available)) {}
            return
        }
        finishAffinity()
        exitProcess(0)
    }

    /**
     * Resumes an immediate update that was interrupted (e.g. user backgrounded the app while
     * the Play update screen was visible). Google requires this to be checked in onResume of
     * the entry activity for [AppUpdateType.IMMEDIATE] flows.
     */
    private fun resumeInProgressAppUpdateIfAny() {
        lifecycleScope.launch {
            val info = runCatching { appUpdateManager.requestAppUpdateInfo() }.getOrNull()
                ?: return@launch
            if (info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                appUpdateManager.startUpdateFlowForResult(
                    info,
                    appUpdateLauncher,
                    AppUpdateOptions.newBuilder(AppUpdateType.IMMEDIATE).build(),
                )
            }
        }
    }

    override fun onSubmitClicked(
        message: String?,
        includeAppData: Boolean,
    ) {
        if (connectivityManager.isNetworkAvailable()) {
            message?.let {
                if (CommonUtils.isSendAppDataToSupportEnabled()) {
                    supportDataViewModel.send(it, includeAppData)
                    return
                }
                viewModel.isSupport = true
                val request =
                    NCDSupportRequest(
                        userId = SecuredPreference.getUserId().toString(),
                        summary = it,
                        healthFacilityId = SecuredPreference.getOrganizationId(),
                    )
                viewModel.createSupportRequest(request)
            }
        } else {
            showErrorDialogue(
                getString(R.string.error),
                getString(R.string.no_internet_error),
                isNegativeButtonNeed = false,
            ) {}
        }
    }

    private fun patientSearchDeepLink() {
        val data: Uri? = intent?.data
        val isDeepLink = data?.getQueryParameter("isDeepLink")
        if (isDeepLink == "true") {
            handleNavigation(true)
            // Perform necessary action when deep link is detected
        }
    }

    private fun showLogoutDialogFlow() {
        showErrorDialogue(
            getString(R.string.alert),
            getString(R.string.logout_alert),
            positiveButtonName = getString(R.string.yes),
            cancelBtnName = getString(R.string.no),
            isNegativeButtonNeed = true,
        ) { isPositive ->
            val isNetworkAvailable = connectivityManager.isNetworkAvailable()

            if (isPositive && SecuredPreference.logout(isNetworkAvailable)) {
                finishLogout()
            } else {
                val homeMenuItem = binding.navView.menu.findItem(R.id.home)
                selectNavigationMenu(homeMenuItem)
            }
        }
    }

    private fun finishLogout() {
        viewModel.setUserJourney(AnalyticsDefinedParams.LOGOUT)
        cancelAllWorker()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }

    companion object {
        /** Max time we hold the splash for the version check before failing open. */
        private const val APP_VERSION_CHECK_TIMEOUT_MS = 5_000L

        /**
         * Stays in memory only while the app process is alive.
         * Killing the app clears it, so the next home open can show the warning again.
         */
        private var lowStorageWarningShownThisProcess = false
    }
}
