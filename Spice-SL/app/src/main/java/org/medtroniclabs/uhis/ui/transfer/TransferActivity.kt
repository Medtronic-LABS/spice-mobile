package org.medtroniclabs.uhis.ui.transfer

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import dagger.hilt.android.AndroidEntryPoint
import org.medtroniclabs.uhis.R
import org.medtroniclabs.uhis.ui.BaseActivity
import org.medtroniclabs.uhis.ui.theme.SpiceTheme
import org.medtroniclabs.uhis.ui.transfer.navigation.TransferNavHost

@AndroidEntryPoint
class TransferActivity : BaseActivity() {
    /**
     * Transfer is a stack of Compose screens. There is no single journey for this host.
     */
    override fun getUserJourney(): String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setMainContentView(transferContent())
        findViewById<View>(R.id.fake_status_bar)?.visibility = View.GONE
        findViewById<View>(R.id.fake_nav_bar)?.visibility = View.GONE
    }

    private fun transferContent(): ComposeView =
        ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SpiceTheme {
                    TransferNavHost(
                        onFinish = ::finish,
                        runWhenOnline = ::runTransferWhenOnline,
                    )
                }
            }
        }

    private fun runTransferWhenOnline(action: () -> Unit) {
        withNetworkCheck(
            connectivityManager = connectivityManager,
            onNetworkAvailable = action,
        )
    }

    companion object {
        fun newIntent(context: Context): Intent = Intent(context, TransferActivity::class.java)
    }
}
