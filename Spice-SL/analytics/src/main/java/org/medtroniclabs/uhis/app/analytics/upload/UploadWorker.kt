package org.medtroniclabs.uhis.app.analytics.upload

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.gson.Gson
import com.google.gson.JsonParser
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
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

class UploadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val repository: AnalyticsRepository = AnalyticsRepository(context)

    private var stopIteration = false

    override suspend fun doWork(): Result {
        Timber.tag("Analytics").d("UploadingLogs")
        val headers = inputData.keyValueMap
        val baseUrl = inputData.getString(AnalyticsDefinedParams.BASE_URL)
        val buildType = inputData.getString(AnalyticsDefinedParams.BUILD_TYPE)
        stopIteration = false
        val allUploaded = generateAnalyticsReport(
            baseUrl,
            headers[AnalyticsDefinedParams.AUTHORIZATION].toString(),
            buildType,
        )
        return if (allUploaded) Result.success() else Result.retry()
    }

    private suspend fun getAllAnalyticsData(): Pair<AnalyticsData, List<Long>>? {
        val list = repository.getAllAnalytics()
        if (list.isEmpty()) return null

        val lastSyncDate = list.maxByOrNull { it.lastSyncDate ?: "--" }?.lastSyncDate ?: "--"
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
            userId = list.first().userId,
            role = list.first().role,
            lastSyncDate = lastSyncDate,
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
    ): Boolean {
        getAllAnalyticsData()?.let { (analyticsData, ids) ->
            try {
                val fileName = AnalyticsUtils.getAnalyticsFileName(analyticsData.userAnalytics.userId)
                FileOutputStream(File(analyticsDirectory(), fileName)).use { outputStream ->
                    outputStream.write(Gson().toJson(analyticsData).toByteArray())
                }

                Timber.tag("Analytics").d("Base URL : $baseUrl")
                Timber.tag("Analytics").d("Header : $authorizationToken")
                Timber.tag("Analytics").d("Build Config : $buildType")
                Timber.tag("Analytics").d("Created file name : $fileName")

                // Only the events written to this file are safe to remove from the DB;
                // any events logged concurrently after the read above stay for the next run.
                repository.deleteAnalyticsByIds(ids)
            } catch (e: Exception) {
                Timber.tag("Analytics").e(e, "Failed to generate analytics report")
            }
        }

        // Upload the file just written above along with any files left over from failed
        // previous runs, even if there was no new data this time.
        return baseUrl?.let {
            uploadFileFilter(initializeApiService(it, authorizationToken, buildType))
        } ?: true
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
    }
}
