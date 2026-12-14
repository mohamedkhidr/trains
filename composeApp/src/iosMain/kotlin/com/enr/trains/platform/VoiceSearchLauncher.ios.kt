package com.enr.trains.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.enr.trains.platform.voice.VoiceSearchError
import com.enr.trains.platform.voice.VoiceSearchResult
import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayAndRecord
import platform.AVFAudio.AVAudioSessionModeMeasurement
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.setActive
import platform.Foundation.NSLocale
import platform.Speech.SFSpeechAudioBufferRecognitionRequest
import platform.Speech.SFSpeechRecognitionTask
import platform.Speech.SFSpeechRecognizer
import platform.Speech.SFSpeechRecognizerAuthorizationStatus
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_SEC
import platform.darwin.dispatch_after
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time

@OptIn(ExperimentalForeignApi::class)
private class IosVoiceRecognizerController {
    private var audioEngine: AVAudioEngine? = null
    private var recognitionRequest: SFSpeechAudioBufferRecognitionRequest? = null
    private var recognitionTask: SFSpeechRecognitionTask? = null
    private var activeSessionId: Long = 0L

    fun start(
        onListeningChange: (Boolean) -> Unit,
        onResult: (VoiceSearchResult) -> Unit,
    ) {
        stop()
        val sessionId = ++activeSessionId

        val recognizer = SFSpeechRecognizer(locale = NSLocale("ar-EG"))
            ?: SFSpeechRecognizer()
        if (recognizer == null || !recognizer.isAvailable()) {
            onListeningChange(false)
            onResult(VoiceSearchResult.Error(VoiceSearchError.UNAVAILABLE))
            return
        }

        SFSpeechRecognizer.requestAuthorization { authStatus ->
            dispatch_async(dispatch_get_main_queue()) {
                if (sessionId != activeSessionId) return@dispatch_async
                if (authStatus != SFSpeechRecognizerAuthorizationStatus.SFSpeechRecognizerAuthorizationStatusAuthorized) {
                    onListeningChange(false)
                    onResult(VoiceSearchResult.Error(VoiceSearchError.PERMISSION_DENIED))
                    return@dispatch_async
                }

                AVAudioSession.sharedInstance().requestRecordPermission { micGranted ->
                    dispatch_async(dispatch_get_main_queue()) {
                        if (sessionId != activeSessionId) return@dispatch_async
                        if (!micGranted) {
                            onListeningChange(false)
                            onResult(VoiceSearchResult.Error(VoiceSearchError.PERMISSION_DENIED))
                            return@dispatch_async
                        }
                        beginCapture(sessionId, recognizer, onListeningChange, onResult)
                    }
                }
            }
        }
    }

    private fun beginCapture(
        sessionId: Long,
        recognizer: SFSpeechRecognizer,
        onListeningChange: (Boolean) -> Unit,
        onResult: (VoiceSearchResult) -> Unit,
    ) {
        try {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryPlayAndRecord, error = null)
            session.setMode(AVAudioSessionModeMeasurement, error = null)
            session.setActive(true, withOptions = AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation, error = null)

            val engine = AVAudioEngine()
            val request = SFSpeechAudioBufferRecognitionRequest().apply {
                shouldReportPartialResults = true
                if (recognizer.supportsOnDeviceRecognition()) {
                    requiresOnDeviceRecognition = true
                }
            }

            audioEngine = engine
            recognitionRequest = request
            var latestTranscript = ""
            var finished = false

            fun finishOnce(result: VoiceSearchResult) {
                if (finished || sessionId != activeSessionId) return
                finished = true
                stop()
                onListeningChange(false)
                onResult(result)
            }

            val inputNode = engine.inputNode
            val recordingFormat = inputNode.outputFormatForBus(0u)
            inputNode.installTapOnBus(0u, bufferSize = 1024u, format = recordingFormat) { buffer, _ ->
                if (buffer != null) {
                    request.appendAudioPCMBuffer(buffer)
                }
            }

            engine.prepare()
            engine.startAndReturnError(null)
            onListeningChange(true)

            recognitionTask = recognizer.recognitionTaskWithRequest(request) { result, error ->
                dispatch_async(dispatch_get_main_queue()) {
                    if (sessionId != activeSessionId || finished) return@dispatch_async
                    val formatted = result?.bestTranscription?.formattedString?.trim().orEmpty()
                    if (formatted.isNotEmpty()) {
                        latestTranscript = formatted
                    }
                    if (result?.isFinal() == true) {
                        if (latestTranscript.isNotEmpty()) {
                            finishOnce(VoiceSearchResult.Success(latestTranscript))
                        } else {
                            finishOnce(VoiceSearchResult.Error(VoiceSearchError.NO_SPEECH))
                        }
                    } else if (error != null) {
                        if (latestTranscript.isNotEmpty()) {
                            finishOnce(VoiceSearchResult.Success(latestTranscript))
                        } else {
                            finishOnce(VoiceSearchResult.Error(VoiceSearchError.FAILED))
                        }
                    }
                }
            }

            val deadline = dispatch_time(DISPATCH_TIME_NOW, 8L * NSEC_PER_SEC.toLong())
            dispatch_after(deadline, dispatch_get_main_queue()) {
                if (sessionId != activeSessionId || finished) return@dispatch_after
                if (latestTranscript.isNotEmpty()) {
                    finishOnce(VoiceSearchResult.Success(latestTranscript))
                } else {
                    finishOnce(VoiceSearchResult.Error(VoiceSearchError.NO_SPEECH))
                }
            }
        } catch (_: Throwable) {
            stop()
            onListeningChange(false)
            onResult(VoiceSearchResult.Error(VoiceSearchError.FAILED))
        }
    }

    fun stop() {
        activeSessionId++
        audioEngine?.stop()
        audioEngine?.inputNode?.removeTapOnBus(0u)
        recognitionRequest?.endAudio()
        recognitionTask?.cancel()
        audioEngine = null
        recognitionRequest = null
        recognitionTask = null
    }
}

@Composable
actual fun rememberVoiceSearchLauncher(
    onListeningChange: (Boolean) -> Unit,
    onResult: (VoiceSearchResult) -> Unit,
): () -> Unit {
    val currentOnListeningChange by rememberUpdatedState(onListeningChange)
    val currentOnResult by rememberUpdatedState(onResult)
    val controller = remember { IosVoiceRecognizerController() }

    DisposableEffect(controller) {
        onDispose { controller.stop() }
    }

    return remember(controller) {
        {
            controller.start(
                onListeningChange = { currentOnListeningChange(it) },
                onResult = { currentOnResult(it) },
            )
        }
    }
}
