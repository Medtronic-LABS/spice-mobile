package org.medtroniclabs.uhis.ui.startup

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.SpiceBaseApplication
import org.medtroniclabs.uhis.app.analytics.utils.AnalyticsDefinedParams
import org.medtroniclabs.uhis.appextensions.openPlayStore
import org.medtroniclabs.uhis.common.CommonUtils
import org.medtroniclabs.uhis.common.LocaleHelper
import org.medtroniclabs.uhis.db.SqlCipherLibraryLoader
import org.medtroniclabs.uhis.ui.landing.LandingActivity
import org.medtroniclabs.uhis.ui.theme.SpiceTextStyles
import org.medtroniclabs.uhis.ui.theme.SpiceTheme

/**
 * Database-independent recovery UI for an incomplete SQLCipher native-library installation.
 *
 * This activity deliberately does not use Hilt or [org.medtroniclabs.uhis.ui.BaseActivity],
 * because either could grow a database dependency and recreate the startup crash.
 */
class SqlCipherRecoveryActivity : AppCompatActivity() {
    private val spiceApplication: SpiceBaseApplication?
        get() = application as? SpiceBaseApplication

    /** Hosts the recovery UI without initializing any database-backed dependencies. */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SpiceTheme {
                SqlCipherRecoveryScreen(
                    onOpenPlayStore = ::openPlayStoreOrShowError,
                    onRetry = ::retryLoading,
                    onCloseApp = ::closeApp,
                )
            }
        }
        spiceApplication?.logUserJourney(AnalyticsDefinedParams.SQLCIPHER_RECOVERY_SCREEN)
    }

    /** Opens this app's Play Store listing, or explains when no compatible store is available. */
    private fun openPlayStoreOrShowError() {
        spiceApplication?.logAnalyticsEvent(AnalyticsDefinedParams.SQLCIPHER_RECOVERY_OPEN_PLAY_STORE_TRIGGERED)
        if (!openPlayStore()) {
            Toast.makeText(this, R.string.please_check_if_play_store_available, Toast.LENGTH_LONG).show()
        }
    }

    /** Retries the native-library load and resumes the original launch when it succeeds. */
    private fun retryLoading() {
        spiceApplication?.logAnalyticsEvent(AnalyticsDefinedParams.SQLCIPHER_RECOVERY_RETRY_TRIGGERED)
        val result = SqlCipherLibraryLoader.load()
        if (result.isSuccess) {
            startActivity(originalLaunchIntent())
            finish()
        } else {
            Toast.makeText(this, R.string.app_installation_still_incomplete, Toast.LENGTH_LONG).show()
        }
    }

    /** Records the action before removing the recovery task. */
    private fun closeApp() {
        spiceApplication?.logAnalyticsEvent(AnalyticsDefinedParams.SQLCIPHER_RECOVERY_CLOSE_APP_TRIGGERED)
        finishAndRemoveTask()
    }

    /** Rebuilds the launch intent so a successful Retry returns through [LandingActivity]. */
    private fun originalLaunchIntent(): Intent {
        val original =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(EXTRA_ORIGINAL_INTENT, Intent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(EXTRA_ORIGINAL_INTENT)
            }

        return Intent(original ?: Intent()).apply {
            setClass(this@SqlCipherRecoveryActivity, LandingActivity::class.java)
        }
    }

    /** Applies the user's locale without relying on the application's database-backed graph. */
    override fun attachBaseContext(newBase: Context?) {
        val localizedContext =
            newBase?.let {
                runCatching { LocaleHelper.onAttach(it, CommonUtils.parseUserLocale()) }.getOrDefault(it)
            }
        super.attachBaseContext(localizedContext)
    }

    companion object {
        private const val EXTRA_ORIGINAL_INTENT = "extra_original_launch_intent"

        /** Creates a recovery intent while preserving the launch request that needs to be resumed. */
        fun createIntent(
            context: Context,
            originalIntent: Intent,
        ): Intent =
            Intent(context, SqlCipherRecoveryActivity::class.java).apply {
                putExtra(EXTRA_ORIGINAL_INTENT, Intent(originalIntent))
            }
    }
}

/**
 * Displays recovery guidance and delegates its three actions to the database-independent host.
 */
@Composable
internal fun SqlCipherRecoveryScreen(
    onOpenPlayStore: () -> Unit,
    onRetry: () -> Unit,
    onCloseApp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val horizontalPadding = dimensionResource(R.dimen._24sdp)
    val verticalPadding = dimensionResource(R.dimen._32sdp)
    val buttonShape = RoundedCornerShape(dimensionResource(R.dimen._8sdp))

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_spice_logo),
            contentDescription = null,
            modifier = Modifier.size(dimensionResource(R.dimen._96sdp)),
        )
        Image(
            painter = painterResource(R.drawable.ic_warning),
            contentDescription = null,
            modifier =
                Modifier
                    .padding(top = dimensionResource(R.dimen._28sdp))
                    .size(dimensionResource(R.dimen._48sdp)),
        )
        Text(
            text = stringResource(R.string.app_installation_incomplete_title),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = dimensionResource(R.dimen._20sdp))
                    .semantics { heading() },
            style =
                SpiceTextStyles.TopBarTitle.copy(
                    color = colorResource(R.color.black),
                    fontSize = 22.sp,
                ),
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.app_installation_incomplete_message),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = dimensionResource(R.dimen._12sdp)),
            style =
                SpiceTextStyles.FieldValue.copy(
                    color = colorResource(R.color.charcoal_grey),
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                ),
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onOpenPlayStore,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = dimensionResource(R.dimen._32sdp))
                    .heightIn(min = dimensionResource(R.dimen._48sdp)),
            shape = buttonShape,
            colors =
                ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
        ) {
            Text(
                text = stringResource(R.string.open_play_store),
                style = SpiceTextStyles.Button.copy(fontSize = 16.sp),
            )
        }
        OutlinedButton(
            onClick = onRetry,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = dimensionResource(R.dimen._12sdp))
                    .heightIn(min = dimensionResource(R.dimen._48sdp)),
            shape = buttonShape,
        ) {
            Text(
                text = stringResource(R.string.retry),
                style = SpiceTextStyles.Button.copy(fontSize = 16.sp),
            )
        }
        TextButton(
            onClick = onCloseApp,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = dimensionResource(R.dimen._8sdp))
                    .heightIn(min = dimensionResource(R.dimen._48sdp)),
        ) {
            Text(
                text = stringResource(R.string.close_app),
                style = SpiceTextStyles.Button.copy(fontSize = 16.sp),
            )
        }
    }
}
