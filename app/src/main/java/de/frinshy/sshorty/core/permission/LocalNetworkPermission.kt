package de.frinshy.sshorty.core.permission

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * Android 17+ blocks connections to local network addresses (192.168.x.x, 10.x.x.x, …) unless the
 * user grants this runtime permission. Most SSH servers people run snippets on live there.
 */
private const val ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
private const val LOCAL_NETWORK_PERMISSION_SDK = 37

/**
 * Asks once for local network access as soon as [needed] (there are servers to reach), and calls
 * [onGranted] when the user allows it so reachability can be checked again. Does nothing before
 * Android 17 or when the permission is already granted.
 */
@Composable
fun LocalNetworkPermissionEffect(needed: Boolean, onGranted: () -> Unit = {}) {
    if (Build.VERSION.SDK_INT < LOCAL_NETWORK_PERMISSION_SDK) return

    val context = LocalContext.current
    val currentOnGranted by rememberUpdatedState(onGranted)
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) currentOnGranted()
    }

    LaunchedEffect(needed) {
        val granted = ContextCompat.checkSelfPermission(context, ACCESS_LOCAL_NETWORK) ==
                PackageManager.PERMISSION_GRANTED
        if (needed && !granted && !asked) {
            asked = true
            launcher.launch(ACCESS_LOCAL_NETWORK)
        }
    }
}
