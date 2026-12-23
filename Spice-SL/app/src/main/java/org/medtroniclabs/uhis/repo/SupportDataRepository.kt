package org.medtroniclabs.uhis.repo

import android.content.Context
import com.google.gson.Gson
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.medtroniclabs.uhis.BuildConfig
import org.medtroniclabs.uhis.app.analytics.db.AnalyticsRepository
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.common.SecuredPreference
import org.medtroniclabs.uhis.data.APIResponse
import org.medtroniclabs.uhis.data.support.SupportDataBundle
import org.medtroniclabs.uhis.data.support.SupportDataManifest
import org.medtroniclabs.uhis.data.support.SupportDataRequest
import org.medtroniclabs.uhis.db.SpiceDataBase
import org.medtroniclabs.uhis.db.SqlCipherLibraryLoader
import org.medtroniclabs.uhis.network.ApiHelper
import org.medtroniclabs.uhis.network.ProgressRequestBody
import org.medtroniclabs.uhis.network.resource.Resource
import org.medtroniclabs.uhis.network.resource.ResourceState
import timber.log.Timber
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import net.zetetic.database.sqlcipher.SQLiteDatabase as CipherSQLiteDatabase

/**
 * Builds and sends support requests with a copy of the app data. The health worker can
 * leave the app data out; the same multipart request is then sent without its `file` part.
 *
 * The bundle is a plain zip of `manifest.json` and `database/SpiceDataBase`, a single database
 * file with the write-ahead log already merged into it.
 * The zip itself is not encrypted: in release builds the database is SQLCipher-encrypted with the
 * flavor's `ROOM_DB_ENCRYPTION_KEY`, as it is on the device, and the manifest holds only sync
 * state. Debug builds keep an unencrypted database, so theirs is sent unencrypted too. Who sent it
 * and from which device is recorded by the backend with the upload.
 *
 * Nothing on the device changes: the database files are copied while a write transaction holds
 * off other writers, the log is merged in the copy only, and no table or sync flag is touched.
 */
@Singleton
class SupportDataRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val spiceDataBase: SpiceDataBase,
    private val apiHelper: ApiHelper,
    private val gson: Gson,
    private val analyticsRepository: AnalyticsRepository,
) {
    private val workDir: File
        get() = File(context.cacheDir, WORK_DIR)

    /**
     * Starts a new bundle, replacing any bundle left from an earlier send. The app data is
     * exported into it only when [includeAppData] is set. Check it with [rejectTooLarge] before
     * uploading.
     */
    fun prepareBundle(includeAppData: Boolean): SupportDataBundle {
        discard()
        val requestId = UUID.randomUUID().toString()
        if (!includeAppData) return SupportDataBundle(requestId, file = null)
        val dir = workDir.apply { mkdirs() }
        val manifestJson = gson.toJson(buildManifest())
        val copyDir = File(dir, DATABASE_COPY_DIR)
        val bundleFile = File(dir, "$BUNDLE_FILE_PREFIX$requestId$BUNDLE_FILE_SUFFIX")
        try {
            val databaseCopy = copyDatabase(copyDir)
            writeZip(bundleFile, manifestJson, listOf("$DATABASE_COPY_DIR/${databaseCopy.name}" to databaseCopy))
        } finally {
            copyDir.deleteRecursively()
        }
        return SupportDataBundle(requestId, bundleFile)
    }

    /**
     * Whether [bundle] is over the backend's upload limit. If so its file is deleted and the size
     * is logged to analytics. Checked before uploading because the server may close the connection
     * on an oversized request before the app can read its response.
     */
    suspend fun rejectTooLarge(bundle: SupportDataBundle): Boolean {
        val sizeBytes = bundle.sizeBytes ?: return false
        if (sizeBytes <= MAX_BUNDLE_SIZE_BYTES) return false
        logUploadFailed(bundle, httpCode = null)
        discard()
        return true
    }

    /**
     * Uploads [bundle] with the health worker's [summary], reporting progress through
     * [onProgress]. Without app data only the `request` part is sent, still as multipart: a JSON
     * body on this path would reach the older support email handler. Success carries the ticket
     * reference, which may be null if the backend sent none. A failed attempt is logged to
     * analytics with the bundle size and HTTP code; a cancelled one is not a failure.
     */
    suspend fun upload(
        bundle: SupportDataBundle,
        summary: String,
        onProgress: (percent: Int) -> Unit,
    ): Resource<String> {
        var httpCode: Int? = null
        return try {
            val request = SupportDataRequest(
                healthFacilityId = SecuredPreference.getOrganizationId(),
                summary = summary,
                requestId = bundle.requestId,
            )
            val body = MultipartBody
                .Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(PART_REQUEST, null, gson.toJson(request).toRequestBody(JSON_MEDIA_TYPE.toMediaType()))
                .apply {
                    bundle.file?.let { addFormDataPart(PART_FILE, it.name, it.asRequestBody(ZIP_MEDIA_TYPE.toMediaType())) }
                }.build()
            val response = apiHelper.sendAppDataToSupport(ProgressRequestBody(body, onProgress))
            httpCode = response.code()
            if (response.isSuccessful) {
                Resource(state = ResourceState.SUCCESS, data = response.body()?.entity?.ticketRef)
            } else {
                val message = runCatching {
                    response.errorBody()?.string()?.let { gson.fromJson(it, APIResponse::class.java)?.message }
                }.getOrNull()
                Resource(state = ResourceState.ERROR, message = message)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Sending the support request failed")
            Resource(state = ResourceState.ERROR)
        }.also { result ->
            if (result.state == ResourceState.ERROR) logUploadFailed(bundle, httpCode)
        }
    }

    private suspend fun logUploadFailed(
        bundle: SupportDataBundle,
        httpCode: Int?,
    ) {
        analyticsRepository.logEvent(
            eventName = AnalyticsDefinedParams.SUPPORT_APP_DATA_UPLOAD_FAILED,
            isCompleted = false,
            additionalParams = mapOf(
                AnalyticsDefinedParams.SUPPORT_DATA_REQUEST_ID to bundle.requestId,
                AnalyticsDefinedParams.SUPPORT_DATA_INCLUDED to (bundle.file != null).toString(),
                AnalyticsDefinedParams.SUPPORT_DATA_SIZE_BYTES to bundle.sizeBytes?.toString(),
                AnalyticsDefinedParams.SUPPORT_DATA_HTTP_CODE to httpCode?.toString(),
            ),
        )
    }

    /**
     * Deletes any bundle and temporary files of this feature.
     */
    fun discard() {
        workDir.deleteRecursively()
    }

    /**
     * Copies the database file and its write-ahead log into [targetDir], then merges the log into
     * the copied database, returning that single file. The write transaction keeps other
     * connections from committing while the files are copied, so the main file and log form one
     * consistent state; it writes nothing itself.
     */
    private fun copyDatabase(targetDir: File): File {
        targetDir.mkdirs()
        val database = context.getDatabasePath(SpiceDataBase.DATABASE_NAME)
        val sources = listOf(database, File(database.path + WAL_SUFFIX)).filter { it.exists() }
        spiceDataBase.runInTransaction {
            sources.forEach { source -> source.copyTo(File(targetDir, source.name), overwrite = true) }
        }
        val databaseCopy = File(targetDir, database.name)
        mergeWriteAheadLog(databaseCopy)
        return databaseCopy
    }

    /**
     * Opens the copied [database] on its own connection and leaves WAL mode, which makes SQLite
     * write the log's pages into the main file and delete the log. Release builds open it with the
     * SQLCipher key, the same way Room does; debug builds keep a plain database.
     *
     * @throws IllegalStateException when the log is still there afterwards
     */
    private fun mergeWriteAheadLog(database: File) {
        if (BuildConfig.DEBUG) {
            FrameworkSQLiteDatabase
                .openDatabase(database.path, null, FrameworkSQLiteDatabase.OPEN_READWRITE)
                .use { db -> db.rawQuery(LEAVE_WAL_MODE, null).use { it.moveToFirst() } }
        } else {
            SqlCipherLibraryLoader.requireLoaded()
            CipherSQLiteDatabase
                .openDatabase(
                    database.path,
                    BuildConfig.ROOM_DB_ENCRYPTION_KEY.toByteArray(Charsets.UTF_8),
                    null,
                    CipherSQLiteDatabase.OPEN_READWRITE,
                    null,
                ).use { db -> db.rawQuery(LEAVE_WAL_MODE, null).use { it.moveToFirst() } }
        }
        check(!File(database.path + WAL_SUFFIX).exists()) { "Write-ahead log was not merged into the database copy" }
    }

    private fun writeZip(
        target: File,
        manifestJson: String,
        entries: List<Pair<String, File>>,
    ) {
        ZipOutputStream(BufferedOutputStream(FileOutputStream(target))).use { zip ->
            zip.putNextEntry(ZipEntry(MANIFEST_ENTRY))
            zip.write(manifestJson.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
            entries.forEach { (name, file) ->
                zip.putNextEntry(ZipEntry(name))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /**
     * Sync state kept in [SecuredPreference] rather than the database, so the uploaded database
     * alone does not show it.
     */
    private fun buildManifest(): SupportDataManifest =
        SupportDataManifest(
            lastSync = listOf(
                SecuredPreference.EnvironmentKey.SERVER_LAST_SYNCED,
                SecuredPreference.EnvironmentKey.HOUSEHOLDS_LAST_SYNCED,
                SecuredPreference.EnvironmentKey.MEMBERS_LAST_SYNCED,
                SecuredPreference.EnvironmentKey.FOLLOW_UPS_LAST_SYNCED_V2,
            ).associate { it.name to SecuredPreference.getString(it.name) },
            pendingSyncRequestIds = SecuredPreference
                .getStringArray(SecuredPreference.EnvironmentKey.OFFLINE_SYNC_REQUEST_ID.name)
                ?.toList()
                .orEmpty(),
        )

    companion object {
        /**
         * The backend's default `SUPPORT_DATA_MAX_FILE_SIZE` in user-service. Change both together.
         */
        private const val MAX_BUNDLE_SIZE_BYTES = 150L * 1024 * 1024
        private const val WORK_DIR = "support_data"
        private const val DATABASE_COPY_DIR = "database"
        private const val WAL_SUFFIX = "-wal"
        private const val LEAVE_WAL_MODE = "PRAGMA journal_mode=DELETE"
        private const val BUNDLE_FILE_PREFIX = "app_data_"
        private const val BUNDLE_FILE_SUFFIX = ".zip"
        private const val MANIFEST_ENTRY = "manifest.json"
        private const val PART_REQUEST = "request"
        private const val PART_FILE = "file"
        private const val JSON_MEDIA_TYPE = "application/json"
        private const val ZIP_MEDIA_TYPE = "application/zip"
    }
}
