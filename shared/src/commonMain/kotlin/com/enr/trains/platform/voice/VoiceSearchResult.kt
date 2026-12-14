package com.enr.trains.platform.voice

enum class VoiceSearchError {
    PERMISSION_DENIED,
    UNAVAILABLE,
    NO_SPEECH,
    FAILED,
}

sealed interface VoiceSearchResult {
    data class Success(val transcript: String) : VoiceSearchResult
    data object Cancelled : VoiceSearchResult
    data class Error(val reason: VoiceSearchError) : VoiceSearchResult
}
