package com.enr.trains.platform

import androidx.compose.runtime.Composable

@Composable
expect fun rememberLocationPermissionRequester(
    onGranted: () -> Unit,
    onDenied: () -> Unit,
): () -> Unit
