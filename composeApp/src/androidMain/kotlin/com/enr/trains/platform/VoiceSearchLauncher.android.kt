package com.enr.trains.platform

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.enr.trains.platform.voice.VoiceSearchError
import com.enr.trains.platform.voice.VoiceSearchResult

@Composable
actual fun rememberVoiceSearchLauncher(
    onListeningChange: (Boolean) -> Unit,
    onResult: (VoiceSearchResult) -> Unit,
): () -> Unit {
    val currentOnListeningChange by rememberUpdatedState(onListeningChange)
    val currentOnResult by rememberUpdatedState(onResult)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { activityResult ->
        currentOnListeningChange(false)
        when (activityResult.resultCode) {
            Activity.RESULT_OK -> {
                val matches = activityResult.data
                    ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                val transcript = matches?.firstOrNull { it.isNotBlank() }?.trim()
                if (transcript != null) {
                    currentOnResult(VoiceSearchResult.Success(transcript))
                } else {
                    currentOnResult(VoiceSearchResult.Error(VoiceSearchError.NO_SPEECH))
                }
            }

            Activity.RESULT_CANCELED -> {
                currentOnResult(VoiceSearchResult.Cancelled)
            }

            else -> {
                currentOnResult(VoiceSearchResult.Error(VoiceSearchError.FAILED))
            }
        }
    }

    return remember(launcher) {
        {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-EG")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "ar-EG")
                putExtra(RecognizerIntent.EXTRA_PROMPT, "اذكر رقم القطار أو محطتي السفر...")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }

            try {
                currentOnListeningChange(true)
                launcher.launch(intent)
            } catch (_: ActivityNotFoundException) {
                currentOnListeningChange(false)
                currentOnResult(VoiceSearchResult.Error(VoiceSearchError.UNAVAILABLE))
            } catch (_: Throwable) {
                currentOnListeningChange(false)
                currentOnResult(VoiceSearchResult.Error(VoiceSearchError.FAILED))
            }
        }
    }
}
