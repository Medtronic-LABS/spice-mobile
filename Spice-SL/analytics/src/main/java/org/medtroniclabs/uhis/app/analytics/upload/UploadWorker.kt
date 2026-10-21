package org.medtroniclabs.uhis.app.analytics.upload

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.gson.Gson
import com.google.gson.JsonParser
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import org.medtroniclabs.uhis.app.analytics.auth.AuthTokenProvider
import org.medtroniclabs.uhis.app.analytics.auth.LastSyncDateProvider
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.app.analytics.model.AnalyticsData
import org.medtroniclabs.uhis.app.analytics.model.AnalyticsDetail
import org.medtroniclabs.uhis.app.analytics.model.AnalyticsEvent
import org.medtroniclabs.uhis.app.analytics.network.ApiService
import org.medtroniclabs.uhis.app.analytics.network.RetrofitHelper
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsUtils
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream

@HiltWorker
class UploadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val authTokenProvider: AuthTokenProvider,
    private val lastSyncDateProvider: LastSyncDateProvider,
) : CoroutineWorker(context, params) {
    private val repository: AnalyticsRepository = AnalyticsRepository(context)

    private var stopIteration = false

    override suspend fun doWork(): Result {
        Timber.tag("Analytics").d("UploadingLogs")
        val baseUrl = inputData.getString(AnalyticsDefinedParams.BASE_URL)
        val buildType = inputData.getString(AnalyticsDefinedParams.BUILD_TYPE)
        val userId = inputData.getString(AnalyticsDefinedParams.USER_ID).orEmpty()
        val role = inputData.getString(AnalyticsDefinedParams.ROLE).orEmpty()
        stopIteration = false
        // uploadMutex lives on the companion object, so it's shared across every UploadWorker
        // instance in this process - the periodic and flush schedules never run this block concurrently.
        val allUploaded = uploadMutex.withLock {
            generateAnalyticsReport(
                baseUrl,
                authTokenProvider.getToken(),
                buildType,
                userId,
                role,
            )
        }
        return if (allUploaded) Result.success() else Result.retry()
    }

    private suspend fun getAllAnalyticsData(
        userId: String,
        role: String,
    ): Pair<AnalyticsData, List<Long>>? {
        val list = repository.getAllAnalytics()
        if (list.isEmpty()) return null

        val lastSyncDate = lastSyncDateProvider.getLastSyncDate().ifBlank { "--" }
        val householdsLastSyncDate = lastSyncDateProvider.getHouseholdsLastSyncDate().ifBlank { "--" }
        val membersLastSyncDate = lastSyncDateProvider.getMembersLastSyncDate().ifBlank { "--" }
        val followUpsLastSyncDate = lastSyncDateProvider.getFollowUpsLastSyncDate().ifBlank { "--" }
        val events = list.map {
            AnalyticsEvent(
                eventId = it.eventId,
                eventType = it.eventType,
                parameter = JsonParser.parseString(it.parameter),
                createdAt = it.createdAt,
                sessionId = it.sessionId,
            )
        }
        val analyticsDetail = AnalyticsDetail(
            userId = userId,
            role = role,
            lastSyncDate = lastSyncDate,
            householdsLastSyncDate = householdsLastSyncDate,
            membersLastSyncDate = membersLastSyncDate,
            followUpsLastSyncDate = followUpsLastSyncDate,
            analytics = events,
        )

        return AnalyticsData(userAnalytics = analyticsDetail) to list.map { it.id }
    }

    // Generating & Saving the json file of analytics data in local, then uploading any pending
    // files. Returns true if every pending file ended up uploaded, false if any failed - the
    // caller uses this to tell WorkManager whether to retry the whole run.
    private suspend fun generateAnalyticsReport(
        baseUrl: String?,
        authorizationToken: String,
        buildType: String?,
        userId: String,
        role: String,
    ): Boolean {
        // A failed drain is not a recoverable "no new data this time" - the rows stay in the DB
        // and the next run re-uploads everything this one just sent. It has to fail the run so
        // WorkManager retries and the problem is visible instead of silent (UHIS-3045).
        var drained = true

        getAllAnalyticsData(userId, role)?.let { (analyticsData, ids) ->
            try {
                val fileName = AnalyticsUtils.getAnalyticsFileName(analyticsData.userAnalytics.userId)
                FileOutputStream(File(analyticsDirectory(), fileName)).use { outputStream ->
                    outputStream.write(Gson().toJson(analyticsData).toByteArray())
                }

                Timber.tag("Analytics").d("Base URL : $baseUrl")
                Timber.tag("Analytics").d("Build Config : $buildType")
                Timber.tag("Analytics").d("Created file name : $fileName")

                // Only the events written to this file are safe to remove from the DB;
                // any events logged concurrently after the read above stay for the next run.
                repository.deleteAnalyticsByIds(ids)
            } catch (e: Exception) {
                drained = false
                Timber.tag("Analytics").e(e, "Failed to generate analytics report for %s events", ids.size)
            }
        }

        // Upload the file just written above along with any files left over from failed
        // previous runs, even if there was no new data this time.
        val allUploaded = baseUrl?.let {
            uploadFileFilter(initializeApiService(it, authorizationToken, buildType))
        } ?: true

        return allUploaded && drained
    }

    // While extracting file from local Directory filtering based on userid
    private suspend fun uploadFileFilter(apiService: ApiService): Boolean {
        val filteredList = listFilesInDirectory()
        Timber.tag("Analytics").d("Total Logs files count : %s", filteredList.size)
        for (file in filteredList) {
            if (stopIteration) break
            if (!uploadFileApiCall(apiService, file)) {
                stopIteration = true
            }
        }
        return !stopIteration
    }

    private suspend fun uploadFileApiCall(
        apiService: ApiService,
        file: File,
    ): Boolean {
        val filePart = prepareFilePart(file)
        return try {
            val response = apiService.uploadFile(filePart)
            if (response.isSuccessful) {
                deleteUploadedFiles(file.name)
                true
            } else {
                Timber.tag("Analytics").w("Upload failed for %s with code %s", file.name, response.code())
                false
            }
        } catch (e: Exception) {
            Timber.tag("Analytics").e(e, "Failed to upload file: %s", file.name)
            false
        }
    }

    private fun prepareFilePart(file: File): MultipartBody.Part =
        MultipartBody.Part.createFormData(
            "file",
            file.name,
            file.asRequestBody("application/json".toMediaTypeOrNull()),
        )

    private fun initializeApiService(
        baseUrl: String,
        authorizationToken: String,
        buildType: String?,
    ): ApiService = RetrofitHelper.initializeRetrofit(baseUrl, authorizationToken, buildType)

    private fun deleteUploadedFiles(fileName: String) {
        Timber.tag("Analytics").i("Need to Delete File Name : %s", fileName)
        val file = File(analyticsDirectory(), fileName)
        if (file.exists()) {
            val deleted = file.delete()
            if (deleted) {
                Timber.tag("Analytics").i("$fileName deleted successfully")
            } else {
                Timber.tag("Analytics").i("Failed to delete $fileName")
            }
        } else {
            Timber.tag("Analytics").i("$fileName does not exist")
        }
    }

    // Analytics report files live in their own subdirectory - isolated from the rest of the
    // app's private storage, so listing/deleting here can never touch an unrelated file.
    private fun analyticsDirectory(): File = File(applicationContext.filesDir, ANALYTICS_DIRECTORY_NAME).apply { mkdirs() }

    private fun listFilesInDirectory(): List<File> =
        analyticsDirectory()
            .listFiles()
            ?.sortedBy { it.name }
            ?: emptyList()

    companion object {
        private const val ANALYTICS_DIRECTORY_NAME = "analytics_reports"
        private val uploadMutex = Mutex()
    }
}
