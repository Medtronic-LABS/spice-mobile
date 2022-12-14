package com.medtroniclabs.spice.ui.landing

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.core.view.GravityCompat
import androidx.core.view.forEach
import androidx.fragment.app.Fragment
import com.google.android.material.navigation.NavigationView
import com.google.firebase.crashlytics.ktx.crashlytics
import com.google.firebase.ktx.Firebase
import com.medtroniclabs.spice.BuildConfig
import com.medtroniclabs.spice.R
import com.medtroniclabs.spice.analytics.FirebaseEventConstants
import com.medtroniclabs.spice.appextensions.safeClickListener
import com.medtroniclabs.spice.common.DeviceInformation
import com.medtroniclabs.spice.common.IntentConstants
import com.medtroniclabs.spice.custom.SecuredPreference
import com.medtroniclabs.spice.data.model.SwitchOrganizationRequest
import com.medtroniclabs.spice.databinding.LandingActivityBinding
import com.medtroniclabs.spice.db.tables.SiteEntity
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams.TagHomeScreen
import com.medtroniclabs.spice.formgeneration.definedproperties.DefinedParams.TagPrivacyPolicy
import com.medtroniclabs.spice.network.resource.ResourceState
import com.medtroniclabs.spice.ui.BaseActivity
import com.medtroniclabs.spice.ui.UIConstants
import com.medtroniclabs.spice.ui.boarding.ChooseSiteDialogueFragment
import com.medtroniclabs.spice.ui.boarding.LoginActivity
import com.medtroniclabs.spice.ui.boarding.listener.SiteSelectionListener
import com.medtroniclabs.spice.ui.home.HomeScreenFragment
import com.medtroniclabs.spice.uploadservice.UploadForegroundService
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LandingActivity : BaseActivity(), NavigationView.OnNavigationItemSelectedListener,
    View.OnClickListener,
    SiteSelectionListener {

    private lateinit var binding: LandingActivityBinding

    private var chooseSiteDialogueFragment: ChooseSiteDialogueFragment? = null

    private val viewModel: LandingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        onBackPressedDispatcher.addCallback(this, onBackPressedCallback)
        binding = LandingActivityBinding.inflate(layoutInflater)
        setMainContentView(binding.root)

        initializeDrawerView()

        updateSideBarFooter()

        initializeHomeViews()

        attachObserver()

        onNavigationItemSelected(binding.navView.menu.findItem(R.id.home))

        viewModel.validateSession()

        SecuredPreference.getUserId().let {
            firebaseAnalytics.setUserId(it)
        }
    }

    private fun initializeDrawerView() {
        val toolBar = binding.appBarMain.toolbar
        setSupportActionBar(toolBar)
        val toggle = ActionBarDrawerToggle(
            this,
            binding.drawerLayout,
            toolBar,
            R.string.navigation_drawer_open,
            R.string.navigation_drawer_close
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()
        binding.navView.setNavigationItemSelectedListener(this)
    }


    private fun updateSideBarFooter() {
            binding.appBarBottom.tvAppVersion.text = "${getString(R.string.app_version)} ${BuildConfig.VERSION_NAME}"
    }

    /**
     * method to Observe live data
     */

    private fun attachObserver() {
        viewModel.siteListLiveData.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> showLoading()
                ResourceState.ERROR -> hideLoading()
                ResourceState.SUCCESS -> {
                    hideLoading()
                    resourceState.data?.let { siteList ->
                        when {
                            siteList.isNullOrEmpty() -> {
                                showSiteError()
                            }
                        }
                    } ?: kotlin.run {
                        showSiteError()
                    }
                }
            }
        }
        viewModel.siteStoredLiveData.observe(this) { status ->
            if (status) {
                applyUserData()
                onNavigationItemSelected(binding.navView.menu.findItem(R.id.home))
            } else {
                showSiteError()
            }
        }
        viewModel.userLogout.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.SUCCESS -> {
                    hideLoading()
                    redirectToLogin()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.LOADING -> {
                    showLoading()
                }
            }
        }

        viewModel.dataCount.observe(this) { count ->
            if (count > 0) {
                callSyncService()
            }
        }

        viewModel.switchOrganizationResponse.observe(this) { resourceState ->
            when (resourceState.state) {
                ResourceState.LOADING -> {
                    showLoading()
                }
                ResourceState.ERROR -> {
                    hideLoading()
                }
                ResourceState.SUCCESS -> {
                    hideLoading()
                    viewModel.selectedSiteEntity?.let {
                        viewModel.storeSelectedEntity(it)
                        Firebase.crashlytics.setCustomKey(IntentConstants.TenantID, it.tenantId)
                    }
                }
            }
        }

    }

    private fun redirectToLogin() {
        startAsNewActivity(Intent(this, LoginActivity::class.java))
    }

    private fun showSiteError() {
        /**
         * this method is not used
         */
    }

    /**
     * method to initialize home view toolbar and views
     */
    private fun initializeHomeViews() {
        viewModel.getSiteList(true)
        applyUserData()
        binding.appBarMain.ivProfile.safeClickListener(this)
    }

    private fun applyUserData() {
        SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
            siteEntity.apply {
                binding.appBarMain.tvTitle.text = name
                binding.appBarMain.tvRole.visibility = View.VISIBLE
                binding.appBarMain.tvRole.text =
                    if (roleName.isNullOrBlank()) getString(R.string.separator_hyphen) else roleName
                role?.let { role ->
                    fetchUserMenuList(role)
                }
            }
        }
    }

    /**
     * Handle navigation view item clicks here.
     */
    override fun onNavigationItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.logout -> {
                if (connectivityManager.isNetworkAvailable()) {
                    viewModel.userLogout(this)
                } else {
                    SecuredPreference.clear(this)
                    redirectToLogin()
                }
            }
        }
        selectNavigationMenu(item)
        displayScreen(item.itemId)
        binding.drawerLayout.closeDrawer(GravityCompat.START)
        return true
    }

    private fun selectNavigationMenu(item: MenuItem) {
        if (binding.navView.menu.size() > 0) {
            binding.navView.menu.forEach { menuItem ->
                menuItem.isChecked = (menuItem.itemId == item.itemId)
            }
        }
    }

    private fun displayScreen(id: Int) {
        when (id) {
            R.id.home -> {
                applyUserData()
                supportFragmentManager.beginTransaction()
                    .replace(R.id.relativelayout, HomeScreenFragment(), TagHomeScreen).commit()
            }
            R.id.offlineData -> {
                viewModel.fetchOfflineScreenedCount()
                OfflineDataDialog.newInstance { startUpload ->
                    if(startUpload) {
                        if(connectivityManager.isNetworkAvailable())
                            callSyncService()
                        else
                            showErrorDialogue(getString(R.string.error),UIConstants.noInternetMessage, isNegativeButtonNeed = false){}
                    }
                    onCancelButtonSelected()
                }.show(supportFragmentManager, OfflineDataDialog.TAG)
            }
            R.id.changeFacility -> {
                logFirebaseEvent(FirebaseEventConstants.change_facility_menu)
                viewModel.siteListLiveData.value?.data?.let {
                    showSiteDialogue(it)
                }
            }
            R.id.privacyPolicy -> {
                binding.appBarMain.tvTitle.text = getString(R.string.privacy_policy)
                binding.appBarMain.tvRole.visibility = View.GONE
                supportFragmentManager.beginTransaction()
                    .replace(R.id.relativelayout, PrivacyPolicyFragment(), TagPrivacyPolicy).commit()
            }
        }
    }

    /**
     * OnClickListener
     */
    override fun onClick(view: View?) {
        when (view?.id) {
            R.id.ivProfile -> {
                viewModel.siteListLiveData.value?.data?.let {
                    showSiteDialogue(it)
                }
            }
        }
    }

    private fun showSiteDialogue(list: List<SiteEntity>) {
        if (connectivityManager.isNetworkAvailable()) {
            chooseSiteDialogueFragment = ChooseSiteDialogueFragment.newInstance(
                ArrayList(list),
                SecuredPreference.getSelectedSiteEntity(), this
            )
            chooseSiteDialogueFragment?.show(supportFragmentManager, ChooseSiteDialogueFragment.TAG)
        } else {
            showErrorDialogue(getString(R.string.error),getString(R.string.no_internet_error),
                false
            ){}
        }
    }

    /**
     * SiteSelectionListener
     */
    override fun onSiteSelected(siteEntity: SiteEntity) {
        siteEntity.let {
            viewModel.selectedSiteEntity = it
            val deviceDetails = DeviceInformation.getDeviceDetails(this)
            viewModel.switchOrganization(
                SwitchOrganizationRequest(it.tenantId.toString(), deviceDetails)
            )
        }
    }

    override fun onCancelButtonSelected() {
        val homeScreenFragment = supportFragmentManager.findFragmentByTag(TagHomeScreen)
        val privacyPolicyFragment = supportFragmentManager.findFragmentByTag(TagPrivacyPolicy)
        if(homeScreenFragment != null) {
            selectNavigationMenu(binding.navView.menu.findItem(R.id.home))
        } else if(privacyPolicyFragment != null) {
            selectNavigationMenu(binding.navView.menu.findItem(R.id.privacyPolicy))
        }
    }

    override fun onResume() {
        super.onResume()
        checkOfflineDataAvailability()
        firebaseConfiguration()
    }

    private fun firebaseConfiguration() {
        SecuredPreference.getUserDetails().let { loginResponse ->
            val crashlytics = Firebase.crashlytics
            crashlytics.setUserId(loginResponse._id.toString())
            crashlytics.setCustomKey(IntentConstants.UserID, loginResponse._id)
            crashlytics.setCustomKey(
                loginResponse._id.toString(),
                DeviceInformation.getDeviceDetails(this).toString()
            )
            loginResponse.username?.let { userName ->
                crashlytics.setCustomKey(IntentConstants.UserName, userName)
            }
            loginResponse.country?.id.toString().let { country ->
                crashlytics.setCustomKey(IntentConstants.Country, country)
            }
        }
    }

    private fun checkOfflineDataAvailability() {
        viewModel.checkOfflineDataCount()
    }

    private fun callSyncService() {
        if (connectivityManager.isNetworkAvailable()) {
            val startIntent = Intent(this, UploadForegroundService::class.java).apply {
                UploadForegroundService.ACTION_START
            }
            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(startIntent)
            } else {
                // Pre-O behavior.
                startService(startIntent)
            }
        }
    }

    private fun fetchUserMenuList(roleName: String) {
        viewModel.getUserMenuListByRole(roleName)
    }

    private val onBackPressedCallback: OnBackPressedCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            backHandelFlow()
        }
    }

    private fun backHandelFlow() {
        if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        } else {
            val currentFragment: Fragment? = supportFragmentManager.findFragmentByTag(TagPrivacyPolicy)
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


}