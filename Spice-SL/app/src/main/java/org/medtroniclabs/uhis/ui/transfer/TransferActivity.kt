package org.medtroniclabs.uhis.ui.transfer

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.WindowCompat
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.theme.SpiceTheme
import org.medtroniclabs.uhis.ui.transfer.navigation.TransferNavHost

@AndroidEntryPoint
class TransferActivity : BaseActivity() {
    override fun getUserJourney(): String? = null

    override fun consumeImeInsets(): Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val composeView =
            ComposeView(this).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    SpiceTheme {
                        TransferNavHost(
                            onFinish = ::finish,
                            runWhenOnline = { action ->
                                withNetworkCheck(
                                    connectivityManager = connectivityManager,
                                    onNetworkAvailable = action,
                                )
                            },
                        )
                    }
                }
            }
        setMainContentView(composeView, isToolbarVisible = false, homeAndBackVisibility = Pair(false, false))

        findViewById<View>(R.id.fake_status_bar)?.visibility = View.GONE
        findViewById<View>(R.id.fake_nav_bar)?.visibility = View.GONE
        window.decorView.post {
            WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        }
    }

    companion object {
        fun newIntent(context: Context): Intent = Intent(context, TransferActivity::class.java)
    }
}
