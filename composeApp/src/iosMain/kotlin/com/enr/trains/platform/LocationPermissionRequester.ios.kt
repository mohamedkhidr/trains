package com.enr.trains.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Composable
actual fun rememberLocationPermissionRequester(
    onGranted: () -> Unit,
    onDenied: () -> Unit,
): () -> Unit {
    val currentOnGranted by rememberUpdatedState(onGranted)
    return remember { { currentOnGranted() } }
}
