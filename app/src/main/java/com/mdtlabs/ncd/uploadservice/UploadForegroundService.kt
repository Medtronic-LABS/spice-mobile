package com.mdtlabs.ncd.uploadservice

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.provider.ContactsContract
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.mdtlabs.ncd.R
import com.mdtlabs.ncd.common.DateUtils
import com.mdtlabs.ncd.common.StringConverter
import com.mdtlabs.ncd.db.tables.ScreeningEntity
import com.mdtlabs.ncd.formgeneration.definedproperties.DefinedParams
import com.mdtlabs.ncd.ui.boarding.repo.OnBoardingRepository
import com.mdtlabs.ncd.ui.screening.repo.ScreeningRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class UploadForegroundService : Service() {

    @Inject
    lateinit var screeningRepository: ScreeningRepository

    @Inject
    lateinit var onBoardingRepo: OnBoardingRepository

    private val totalSkipCount = 2
    private val initialCounter = 1

    private lateinit var notificationManager: NotificationManager

    private var isServiceRunning = false

    private var screeningUploadList: List<ScreeningEntity>? = null

    private val notificationId = 1

    private val notificationChannelId = "ncd"

    private val job = SupervisorJob()

    private val scope = CoroutineScope(Dispatchers.IO + job)

    companion object {

        const val ACTION_START =
            "${ContactsContract.Directory.PACKAGE_NAME}.action.START_UPLOAD_SERVICE"
        const val ACTION_STOP =
            "${ContactsContract.Directory.PACKAGE_NAME}.action.STOP_UPLOAD_SERVICE"

        fun startService(context: Context, message: String) {
            val startIntent = Intent(context, UploadForegroundService::class.java).apply {
                action = message
            }
            ContextCompat.startForegroundService(context, startIntent)
        }

        fun stopUploadService(context: Context) {
            val stopIntent = Intent(context, UploadForegroundService::class.java)
            context.stopService(stopIntent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        startDataUpload()
        Timber.i("Service onCreate")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        Timber.i("Service onStartCommand")
        intent?.apply {
            action?.let {
                if (isServiceRunning) {
                    if (it == ACTION_STOP) {
                        stopService()
                    }
                } else {
                    if (it == ACTION_START) {
                        isServiceRunning = true
                        createNotificationChannel()
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun createNotificationChannel() {

        val titleText = getString(R.string.app_name)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationChannel = NotificationChannel(
                notificationChannelId,
                titleText,
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(notificationChannel)
        }
        val bigTextStyle = NotificationCompat.BigTextStyle()
            .bigText(getString(R.string.data_sync_started))
            .setBigContentTitle(titleText)
        val notificationCompatBuilder =
            NotificationCompat.Builder(
                applicationContext,
                notificationChannelId
            )
        val notification: Notification = notificationCompatBuilder
            .setStyle(bigTextStyle)
            .setContentTitle(titleText)
            .setContentText(getString(R.string.data_sync_started))
            .setSmallIcon(R.mipmap.ic_launcher)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        startForeground(notificationId, notification)
    }

    private fun startDataUpload() {

        scope.launch {
            screeningUploadList = screeningRepository.getAllScreeningRecords(false)


            val screeningEntityAsync = async {
                uploadAPIServiceCall(0, initialCounter)
            }
            if (screeningEntityAsync.await().isSuccess) {
                //delete all synced screening entities
                screeningRepository.deleteUploadedScreeningRecords(DateUtils.getTodayDateInMilliseconds())
            }
            stopService()
        }
    }


    private suspend fun uploadAPIServiceCall(index: Int, skipCounter: Int): Result<Boolean> {

        screeningUploadList ?: return Result.success(value = false)

        screeningUploadList?.apply {
            if (index < size) {
                get(index).apply {
                    val generalData: Map<String, Any>? =
                        StringConverter.convertGivenStringToMap(generalDetails)
                    val rootJson: JsonObject? = JsonParser().parse(screeningDetails).asJsonObject
                    rootJson?.let {
                        if (generalData != null) {
                            if (generalData.containsKey(DefinedParams.Site_Id))
                                it.addProperty(
                                    DefinedParams.Site,
                                    generalData[DefinedParams.Site_Id] as String
                                )
                            if (generalData.containsKey(DefinedParams.Category))
                                it.addProperty(
                                    DefinedParams.Category,
                                    generalData[DefinedParams.Category] as String
                                )
                            if (generalData.containsKey(DefinedParams.CategoryType))
                                it.addProperty(
                                    DefinedParams.Type,
                                    generalData[DefinedParams.CategoryType] as String
                                )
                            else
                                it.addProperty(DefinedParams.Type, "")
                        }
                        it.addProperty(DefinedParams.TenantId, "618d120666ec3a00110ac226")
                        it.addProperty(DefinedParams.Country, "618d0db8ef246100320ecf70")
                        val response = onBoardingRepo.createPatientScreening(it)

                        if (response.isSuccessful) {
                            val responseBody = response.body()
                            responseBody?.let {
                                screeningRepository.updateScreeningRecordById(
                                    id,
                                    true
                                )
                                Timber.i("Screening record status updated $id")
                                uploadAPIServiceCall(index + 1, initialCounter)
                            }
                        } else
                            uploadAPIServiceCall(
                                if (skipCounter < totalSkipCount) index else index + 1,
                                if (skipCounter < totalSkipCount) skipCounter + 1 else initialCounter
                            )
                    }
                }
            } else {
                return Result.success(true)
            }
        }

        return Result.success(false)
    }

    override fun onBind(p0: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        Timber.d("Service Destroyed")
        if (job.isActive)
            job.cancel()
        super.onDestroy()
    }

    private fun stopService() {
        Timber.d("Task Stopped")
        stopForeground(true)
        stopSelf()
    }
}