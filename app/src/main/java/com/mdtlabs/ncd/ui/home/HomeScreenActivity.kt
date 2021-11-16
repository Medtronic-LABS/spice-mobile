package com.mdtlabs.ncd.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.IntentConstants
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.custom.SecuredPreference
import com.mdtlabs.ncd.databinding.ActivityHomeScreenBinding
import com.mdtlabs.ncd.db.tables.SiteEntity
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.network.resource.ResourceState
import com.mdtlabs.ncd.ui.BaseActivity
import com.mdtlabs.ncd.ui.boarding.ChooseSiteDialogueFragment
import com.mdtlabs.ncd.ui.boarding.listener.SiteSelectionListener
import com.mdtlabs.ncd.ui.home.adapter.ActivitiesAdapter
import com.mdtlabs.ncd.ui.screening.GeneralDetailsActivity
import com.mdtlabs.ncd.ui.screening.TermsAndConditionActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeScreenActivity : BaseActivity(), View.OnClickListener, SiteSelectionListener,
    WorkFlowSelectionListener {

    lateinit var binding: ActivityHomeScreenBinding

    private val viewModel: HomeViewModel by viewModels()

    private var chooseSiteDialogueFragment: ChooseSiteDialogueFragment? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeScreenBinding.inflate(layoutInflater)
        setMainContentView(binding.root)
        initializeHomeViews()
        attachObserver()
    }

    private fun attachObserver() {
        viewModel.siteListLiveData.observe(this, { resourceState ->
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
        })
        viewModel.siteStoredLiveData.observe(this, { status ->
            if (status) {
                chooseSiteDialogueFragment?.dismiss()
                applyUserData()
            } else {
                showSiteError()
            }
        })
    }

    private fun showSiteError() {

    }

    /**
     * method to initialize home view toolbar and views
     */
    private fun initializeHomeViews() {
        applyUserData()
        viewModel.getSiteList(true)
        binding.ivProfile.setOnClickListener(this)
        setAdapterViews()
    }

    private fun setAdapterViews() {
        binding.rvActivitiesList.layoutManager = LinearLayoutManager(this)
        binding.rvActivitiesList.adapter = ActivitiesAdapter(getRoleBasedActivitesList(), this)
    }

    private fun getRoleBasedActivitesList(): ArrayList<String> {
        val list = ArrayList<String>()
        list.add(DefinedParams.Screening)
        list.add(DefinedParams.Enrolment)
        return list
    }

    private fun applyUserData() {
        SecuredPreference.getSelectedSiteEntity()?.let { siteEntity ->
            siteEntity.apply {
                binding.tvTitle.text = name
                binding.tvRole.text =
                    StringConverter.getRoleReadableName(role) ?: getString(R.string.label)
            }
        }
    }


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
        chooseSiteDialogueFragment = ChooseSiteDialogueFragment.newInstance(
            ArrayList(list),
            SecuredPreference.getSelectedSiteEntity(),
            listener = this
        )
        chooseSiteDialogueFragment?.show(supportFragmentManager, ChooseSiteDialogueFragment.TAG)
    }

    override fun onSiteSelected(siteEntity: SiteEntity) {
        viewModel.storeSelectedEntity(siteEntity)
    }

    override fun onWorkflowSelected(name: String) {
        handleWorkFlowSelection(name)
    }

    private fun handleWorkFlowSelection(name: String) {
        when (name) {
            DefinedParams.Screening -> {
                startActivity(Intent(this, GeneralDetailsActivity::class.java))
            }
            DefinedParams.Enrolment -> {
                val intent = Intent(this, TermsAndConditionActivity::class.java)
                intent.putExtra(IntentConstants.IntentEnrollment, true)
                startActivity(intent)
            }
        }
    }
}