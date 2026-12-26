package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiRepository
import com.example.data.local.ChatDatabase
import com.example.data.local.ChatEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG = "MainViewModel"

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val chatDao = ChatDatabase.getDatabase(application).chatDao()
    private val aiRepository = AiRepository()

    val messages: StateFlow<List<ChatEntity>> = chatDao.getAllMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _assistantState = MutableStateFlow("idle") // "idle", "listening", "thinking", "speaking"
    val assistantState: StateFlow<String> = _assistantState.asStateFlow()

    private val _language = MutableStateFlow("en") // "en" or "hi"
    val language: StateFlow<String> = _language.asStateFlow()

    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null

    init {
        initTts()
    }

    private fun initTts() {
        tts = TextToSpeech(getApplication()) { status ->
            if (status == TextToSpeech.SUCCESS) {
                updateTtsLanguage(_language.value)
            }
        }
    }

    private fun updateTtsLanguage(lang: String) {
        val locale = if (lang == "hi") Locale("hi", "IN") else Locale.ENGLISH
        tts?.language = locale
    }

    fun toggleLanguage() {
        val newLang = if (_language.value == "en") "hi" else "en"
        _language.value = newLang
        updateTtsLanguage(newLang)
        speak(if (newLang == "hi") "नमस्ते बॉस, भाषा हिंदी पर सेट हो गई है।" else "Language switched to English, Sir.")
    }

    fun speak(text: String) {
        if (text.isNotBlank()) {
            _assistantState.value = "speaking"
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "BABY_AI_TTS")
            // Reset to idle after estimated speech duration or when done
            viewModelScope.launch {
                kotlinx.coroutines.delay((text.length * 75).coerceAtLeast(1500).toLong())
                if (_assistantState.value == "speaking") {
                    _assistantState.value = "idle"
                }
            }
        }
    }

    fun sendMessage(userText: String, speakOut: Boolean = true) {
        if (userText.isBlank()) return
        val currentLang = _language.value

        viewModelScope.launch {
            // 1. Insert user message
            chatDao.insertMessage(
                ChatEntity(sender = "user", message = userText, language = currentLang)
            )

            _assistantState.value = "thinking"

            // Build history context
            val history = messages.value.map { it.sender to it.message }

            val responsePlaceholderId = System.currentTimeMillis()
            var accumulatedReply = ""

            try {
                aiRepository.generateChatStream(history, userText) { chunkText ->
                    accumulatedReply = chunkText
                    _assistantState.value = "thinking"
                }

                if (accumulatedReply.isBlank()) {
                    accumulatedReply = if (currentLang == "hi") "क्षमा करें, मैं इस समय उत्तर देने में असमर्थ हूँ।" else "I am unable to process that request at the moment, Sir."
                }

                chatDao.insertMessage(
                    ChatEntity(sender = "baby_ai", message = accumulatedReply, language = currentLang)
                )

                _assistantState.value = "idle"
                if (speakOut) {
                    speak(accumulatedReply)
                }

            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                val errorMsg = if (currentLang == "hi") "त्रुटि: ${e.localizedMessage ?: "अज्ञात त्रुटि"}" else "Error: ${e.localizedMessage ?: "Unknown error occurred"}"
                chatDao.insertMessage(
                    ChatEntity(sender = "baby_ai", message = errorMsg, language = currentLang)
                )
                _assistantState.value = "idle"
                if (speakOut) {
                    speak(errorMsg)
                }
            }
        }
    }

    fun startListening(onResult: (String) -> Unit) {
        val context = getApplication<Application>()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.e(TAG, "Speech recognition not available")
            return
        }

        try {
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _assistantState.value = "listening"
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        _assistantState.value = "thinking"
                    }
                    override fun onError(error: Int) {
                        Log.e(TAG, "Speech recognition error: $error")
                        _assistantState.value = "idle"
                    }
                    override fun onResults(results: Bundle?) {
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            val spokenText = matches[0]
                            onResult(spokenText)
                        }
                        _assistantState.value = "idle"
                    }
                    override fun onPartialResults(partialResults: Bundle?) {}
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (_language.value == "hi") "hi-IN" else "en-US")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start speech recognizer", e)
            _assistantState.value = "idle"
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop speech recognizer", e)
        }
        if (_assistantState.value == "listening") {
            _assistantState.value = "idle"
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            chatDao.clearHistory()
        }
    }

    override fun onCleared() {
        super.onCleared()
        tts?.stop()
        tts?.shutdown()
        speechRecognizer?.destroy()
    }
}
