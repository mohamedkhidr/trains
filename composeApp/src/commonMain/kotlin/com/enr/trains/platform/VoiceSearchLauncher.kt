package com.enr.trains.platform

import androidx.compose.runtime.Composable
import com.enr.trains.platform.voice.VoiceSearchResult

@Composable
expect fun rememberVoiceSearchLauncher(
    onListeningChange: (Boolean) -> Unit,
    onResult: (VoiceSearchResult) -> Unit,
): () -> Unit
