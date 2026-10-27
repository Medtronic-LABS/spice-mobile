package org.medtroniclabs.uhis.ui.landing

import android.os.Bundle
import androidx.activity.OnBackPressedCallback
import androidx.activity.viewModels
import androidx.appcompat.content.res.AppCompatResources
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.WORKER_UNIQUE_NAME
import org.medtroniclabs.uhis.appextensions.WORKER_UNIQUE_NAME_GET_STATUS
import org.medtroniclabs.uhis.appextensions.gone
import org.medtroniclabs.uhis.appextensions.visible
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant
import org.medtroniclabs.uhis.data.offlinesync.utils.OfflineConstant.KEY_REQUESTS_ID
import org.medtroniclabs.uhis.databinding.FragmentOfflineSyncBinding
import org.medtroniclabs.uhis.offlinesync.GetSyncStatusWorker
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.landing.adapter.OfflineSyncEntitiesAdapter
import org.medtroniclabs.uhis.ui.landing.viewmodel.OfflineSyncViewModel
import java.util.concurrent.TimeUnit

@AndroidEntryPoint
class OfflineSyncActivity : BaseActivity() {
    private val viewModel: OfflineSyncViewModel by viewModels()
    private lateinit var binding: FragmentOfflineSyncBinding
    private lateinit var unSyncedCountAdapter: OfflineSyncEntitiesAdapter
    private val getStatusStartTimer = 30L // Seconds

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = FragmentOfflineSyncBinding.inflate(layoutInflater)
        setContentView(binding.root)

        overrideBackPress()

        setListener()
        initObserver()
    }

    override fun getUserJourney(): String = AnalyticsDefinedParams.OFFLINE_SYNC_SCREEN

    private fun setListener() {
        binding.rvUnSyncedDetail.layoutManager = LinearLayoutManager(this)
        unSyncedCountAdapter = OfflineSyncEntitiesAdapter()
        binding.rvUnSyncedDetail.adapter = unSyncedCountAdapter

        binding.btnStart.setOnClickListener {
            viewModel.setAnalyticsData(
                eventName = "${AnalyticsDefinedParams.OFFLINE_SYNC_SCREEN} ${AnalyticsDefinedParams.START_BUTTON_TRIGGERED}",
            )
            if (isManualTriggerBlocked()) {
                showAlreadyRunningPopup()
            } else {
                initiateUpload()
            }
        }

        binding.btnCancel.setOnClickListener {
            viewModel.setAnalyticsData(
                eventName = "${AnalyticsDefinedParams.OFFLINE_SYNC_SCREEN} ${AnalyticsDefinedParams.CANCEL_BUTTON_TRIGGERED}",
            )
            finish()
        }

        binding.btnOkay.setOnClickListener {
            if (binding.btnOkay.text.toString() == getString(R.string.retry)) {
                viewModel.setAnalyticsData(
                    eventName = "${AnalyticsDefinedParams.OFFLINE_SYNC_SCREEN} ${AnalyticsDefinedParams.RETRY_BUTTON_TRIGGERED}",
                )
                val requestIds =
                    SecuredPreference.getStringArray(SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name)
                requestIds?.let {
                    initiateGetStatus(it.toList())
                }
            } else {
                viewModel.setAnalyticsData(
                    eventName = "${AnalyticsDefinedParams.OFFLINE_SYNC_SCREEN} ${AnalyticsDefinedParams.OKAY_BUTTON_TRIGGERED}",
                )
                finish()
            }
        }
    }

    private fun showAlreadyRunningPopup() {
        showErrorDialogue(
            getString(R.string.alert),
            getString(R.string.background_sync_in_progress),
            isNegativeButtonNeed = false,
        ) {
            finish()
        }
    }

    /**
     * Returns true if any of the worker for Post is already running
     */
    private fun isSyncWorkerAlreadyRunning(): Boolean {
        val workManager = WorkManager.getInstance(this)
        // Both lanes count. A running status poller used to be invisible here because it was
        // enqueued with no unique name, so a manual trigger could start a second actor against
        // the same request id.
        //
        // One WorkQuery covering both names rather than a call per name: this runs on the main
        // thread from a click handler, and each get() blocks on the WorkManager database.
        val query = WorkQuery.fromUniqueWorkNames(WORKER_UNIQUE_NAME, WORKER_UNIQUE_NAME_GET_STATUS)
        return workManager.getWorkInfos(query).get().any {
            it.state == WorkInfo.State.RUNNING
        }
    }

    private fun isManualTriggerBlocked() = isSyncWorkerAlreadyRunning() || viewModel.isPostOfflineSyncAlreadyRunning()

    private fun initiateUpload() {
        if (viewModel.connectivityManager.isNetworkAvailable()) {
            if (isManualTriggerBlocked()) {
                showAlreadyRunningPopup()
                return
            }
            showProgressView()
            viewModel.startUploadingData()
        } else {
            showErrorDialogue(
                getString(R.string.title_no_network),
                getString(R.string.message_no_network),
                isNegativeButtonNeed = false,
            ) { _ -> }
        }
    }

    private fun initObserver() {
        viewModel.unSyncedCountLiveData.observe(this) {
            unSyncedCountAdapter.updateList(it)
        }

        viewModel.lastSyncedAtLiveData.observe(this) {
            binding.tvLastSyncedAt.text = it
        }

        viewModel.oldRequestIdsLiveData.observe(this) {
            if (viewModel.connectivityManager.isNetworkAvailable()) {
                initiateGetStatus(it)
            } else {
                showErrorDialogue(
                    getString(R.string.title_no_network),
                    getString(R.string.message_no_network),
                    isNegativeButtonNeed = false,
                ) { _ ->
                    finish()
                }
            }
        }

        viewModel.postRequestIdsLiveData.observe(this) { requestIds ->
            if (viewModel.connectivityManager.isNetworkAvailable()) {
                if (requestIds.isNotEmpty()) {
                    startGetSyncStatusWorkManager(requestIds.toTypedArray(), getStatusStartTimer)
                } else {
                    startGetSyncStatusWorkManager(arrayOf(), 0)
                }
            } else {
                showErrorDialogue(
                    getString(R.string.title_no_network),
                    getString(R.string.message_no_network),
                    isNegativeButtonNeed = false,
                ) { _ ->
                    finish()
                }
            }
        }

        viewModel.progressLiveData.observe(this) {
            binding.progressBar.progress = it
            binding.tvOfflineSyncProgress.text = getString(R.string.sync_progress_percent, it)
        }

        viewModel.statusLiveData.observe(this) {
            showCompletionView(it.first, it.second)
        }

        // The pre-check in initiateUpload() can pass and a worker still take the gate before the
        // post starts, so the same popup is shown here rather than leaving the progress view
        // spinning on an upload that never ran.
        viewModel.syncBlockedLiveData.observe(this) {
            showAlreadyRunningPopup()
        }
    }

    private fun initiateGetStatus(arr: List<String?>) {
        showProgressView()
        viewModel.startProgress(getStatusStartTimer)
        startGetSyncStatusWorkManager(arr.toTypedArray(), 0)
    }

    private fun startGetSyncStatusWorkManager(
        requestIds: Array<String?>,
        duration: Long,
    ) {
        val workManager = WorkManager.getInstance(this)

        val data = Data
            .Builder()
            .putStringArray(KEY_REQUESTS_ID, requestIds)
            .build()

        val constrain = Constraints
            .Builder()
            // .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val getSyncStatusWorker = OneTimeWorkRequestBuilder<GetSyncStatusWorker>()
            .setInitialDelay(duration, TimeUnit.SECONDS)
            .setInputData(data)
            .setConstraints(constrain)
            .build()

        // REPLACE, for the two policies this rules out:
        //
        // KEEP would silently discard the new request whenever one was already in the lane,
        // leaving the progress view observing a worker that never runs.
        //
        // APPEND_OR_REPLACE kept it but chained it behind the running poller, so it sat BLOCKED
        // until that one finished - up to this worker's whole runtime budget - with the progress
        // view spinning throughout. It also merged the parent's output Data into this request's
        // input via OverwritingInputMerger, mixing a previous run's failureReason into a fresh
        // run's input.
        //
        // REPLACE cancels the in-flight poller instead. Safe because that poller's batch id lives
        // in OFFLINE_SYNC_REQUEST_ID, so ScheduledSyncWork.getSyncStatus picks it up on the next
        // cycle, and because fetchSyncedData only advances the last-synced watermark after the
        // download has been saved - a cancelled fetch re-runs rather than being skipped. It also
        // keeps the single-poller guarantee a plain enqueue() lost, which allowed unlimited
        // concurrent instances each holding its own captured request id.
        workManager.enqueueUniqueWork(
            WORKER_UNIQUE_NAME_GET_STATUS,
            ExistingWorkPolicy.REPLACE,
            getSyncStatusWorker,
        )

        workManager.getWorkInfoByIdLiveData(getSyncStatusWorker.id).observe(this) { workerInfo ->
            workerInfo ?: return@observe
            if (workerInfo.state == WorkInfo.State.SUCCEEDED) {
                binding.btnOkay.text = getString(R.string.okay)
                viewModel.syncCompleted(true)
            } else if (workerInfo.state == WorkInfo.State.FAILED) {
                // The reason distinguishes the two retryable causes from a genuine sync failure.
                // A gate timeout in particular means a background sync was still running and this
                // poll never got to start - naming that is the difference between "try again in a
                // moment" and the generic failure it used to report.
                when (workerInfo.outputData.getString(OfflineConstant.KEY_FAILURE_REASON)) {
                    OfflineConstant.FAILURE_REASON_NO_NETWORK -> {
                        binding.btnOkay.text = getString(R.string.retry)
                        viewModel.syncCompleted(message = getString(R.string.message_no_network))
                    }

                    OfflineConstant.FAILURE_REASON_SYNC_IN_PROGRESS -> {
                        binding.btnOkay.text = getString(R.string.retry)
                        viewModel.syncCompleted(message = getString(R.string.background_sync_in_progress))
                    }

                    else -> {
                        viewModel.syncCompleted()
                    }
                }
            }
        }
    }

    private fun showProgressView() {
        binding.clBeforeSync.gone()
        binding.clAfterSync.gone()
        binding.clSyncInProgress.visible()
    }

    private fun showCompletionView(
        isSuccess: Boolean = false,
        message: String? = null,
    ) {
        binding.clAfterSync.gone()
        binding.clSyncInProgress.gone()
        binding.clAfterSync.visible()
        if (isSuccess) {
            binding.statusImage.setImageDrawable(AppCompatResources.getDrawable(this, R.drawable.success_icon))
            binding.tvOfflineSyncCompleted.text = getString(R.string.offline_data_completion)
        } else {
            binding.statusImage.setImageDrawable(AppCompatResources.getDrawable(this, R.drawable.ic_failed))
            binding.tvOfflineSyncCompleted.text = message ?: getString(R.string.offline_data_failed)
        }
    }

    private fun overrideBackPress() {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Handle the back button event
                // For example, finish the activity
                // finish()
            }
        }
        onBackPressedDispatcher.addCallback(this, callback)
    }
}
