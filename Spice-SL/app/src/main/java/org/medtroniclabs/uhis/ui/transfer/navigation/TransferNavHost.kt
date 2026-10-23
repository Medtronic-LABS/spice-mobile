package org.medtroniclabs.uhis.ui.transfer.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController

@Composable
fun TransferNavHost(
    onFinish: () -> Unit,
    runWhenOnline: (action: () -> Unit) -> Unit,
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = TransferGraph,
    ) {
        transferGraph(
            navController = navController,
            onFinish = onFinish,
            runWhenOnline = runWhenOnline,
        )
    }
}
