package org.medtroniclabs.uhis.db

/**
 * Loads SQLCipher's native library once for this process.
 *
 * Keeping this separate from Room creation lets the launcher detect an incomplete native-library
 * installation and show a recovery screen instead of crashing while Hilt creates the database.
 *
 * See [Zetetic's SQLCipher for Android guidance](https://discuss.zetetic.net/t/sqlcipher-for-android-and-unsatisfiedlinkerror/7072).
 */
object SqlCipherLibraryLoader {
    private const val LIBRARY_NAME = "sqlcipher"

    @Volatile
    private var isLoaded = false

    fun load(): Result<Unit> = loadWith(System::loadLibrary)

    fun requireLoaded() {
        load().getOrThrow()
    }

    internal fun loadWith(loadLibrary: (String) -> Unit): Result<Unit> =
        synchronized(this) {
            if (isLoaded) return@synchronized Result.success(Unit)

            try {
                loadLibrary(LIBRARY_NAME)
                isLoaded = true
                Result.success(Unit)
            } catch (error: UnsatisfiedLinkError) {
                // Do not cache failures: Retry may succeed if Android finishes repairing an update.
                Result.failure(error)
            }
        }

    internal fun resetForTest() {
        synchronized(this) {
            isLoaded = false
        }
    }
}
