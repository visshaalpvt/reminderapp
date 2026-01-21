package com.tamilreminder.app.util

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale

/**
 * Tamil Text-to-Speech Helper
 * Handles all TTS operations for speaking reminders in Tamil
 * 
 * Features:
 * - Tamil language support (ta-IN)
 * - Natural speech with adjusted pitch and rate
 * - Offline support when Tamil TTS is installed
 * - Fallback to English if Tamil is unavailable
 */
class TamilTTSHelper(
    private val context: Context,
    private val onInitialized: (() -> Unit)? = null,
    private val onError: ((String) -> Unit)? = null
) : TextToSpeech.OnInitListener {
    
    companion object {
        private const val TAG = "TamilTTSHelper"
        
        // Tamil locale
        val LOCALE_TAMIL = Locale("ta", "IN")
        
        // Speech parameters for natural sounding voice
        const val SPEECH_RATE = 0.9f        // Adjusted for better clarity
        const val SPEECH_PITCH = 1.05f      // Slightly higher pitch for crispness
        const val SPEECH_RATE_SLOW = 0.75f  // For elderly users
    }
    
    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private var isTamilAvailable = false
    private var currentUtteranceId = 0
    
    // Callbacks for speech events
    private var onSpeakStart: (() -> Unit)? = null
    private var onSpeakDone: (() -> Unit)? = null
    private var onSpeakError: ((String) -> Unit)? = null
    
    init {
        tts = TextToSpeech(context, this)
    }
    
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            // Try to set Tamil language
            val result = tts?.setLanguage(LOCALE_TAMIL)
            
            isTamilAvailable = when (result) {
                TextToSpeech.LANG_MISSING_DATA,
                TextToSpeech.LANG_NOT_SUPPORTED -> {
                    Log.w(TAG, "Tamil language not available, falling back to English")
                    // Try English as fallback
                    tts?.setLanguage(Locale.US)
                    false
                }
                else -> {
                    Log.i(TAG, "Tamil language initialized successfully")
                    true
                }
            }
            
            // Try to set a high quality voice
            setHighQualityTamilVoice()
            
            // Set speech parameters
            tts?.setSpeechRate(SPEECH_RATE)
            tts?.setPitch(SPEECH_PITCH)
            
            // Set up progress listener
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    Log.d(TAG, "Speech started: $utteranceId")
                    onSpeakStart?.invoke()
                }
                
                override fun onDone(utteranceId: String?) {
                    Log.d(TAG, "Speech completed: $utteranceId")
                    onSpeakDone?.invoke()
                }
                
                override fun onError(utteranceId: String?) {
                    Log.e(TAG, "Speech error: $utteranceId")
                    onSpeakError?.invoke("Speech error occurred")
                }
                
                @Deprecated("Deprecated in API level 21")
                override fun onError(utteranceId: String?, errorCode: Int) {
                    super.onError(utteranceId, errorCode)
                    Log.e(TAG, "Speech error: $utteranceId, code: $errorCode")
                    onSpeakError?.invoke("Speech error: $errorCode")
                }
            })
            
            isInitialized = true
            onInitialized?.invoke()
            
        } else {
            Log.e(TAG, "TTS initialization failed with status: $status")
            onError?.invoke("Text-to-Speech initialization failed")
        }
    }
    
    /**
     * Speak the given text in Tamil
     * @param text The text to speak
     * @param queueMode Whether to add to queue or flush existing
     * @param onStart Callback when speech starts
     * @param onDone Callback when speech completes
     * @param onError Callback on error
     */
    fun speak(
        text: String,
        queueMode: Int = TextToSpeech.QUEUE_FLUSH,
        onStart: (() -> Unit)? = null,
        onDone: (() -> Unit)? = null,
        onError: ((String) -> Unit)? = null
    ) {
        if (!isInitialized) {
            Log.w(TAG, "TTS not initialized yet")
            onError?.invoke("TTS not ready")
            return
        }
        
        this.onSpeakStart = onStart
        this.onSpeakDone = onDone
        this.onSpeakError = onError
        
        val utteranceId = "utterance_${++currentUtteranceId}"
        
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_ALARM)
        }
        
        tts?.speak(text, queueMode, params, utteranceId)
    }
    
    /**
     * Speak with specific rate
     */
    fun speakWithRate(text: String, rate: Float, onDone: (() -> Unit)? = null) {
        tts?.setSpeechRate(rate)
        speak(text, onDone = {
            tts?.setSpeechRate(SPEECH_RATE) // Reset to default
            onDone?.invoke()
        })
    }
    
    /**
     * Speak slowly (for elderly users)
     */
    fun speakSlowly(text: String, onDone: (() -> Unit)? = null) {
        speakWithRate(text, SPEECH_RATE_SLOW, onDone)
    }
    
    /**
     * Stop any ongoing speech
     */
    fun stop() {
        tts?.stop()
    }
    
    /**
     * Check if currently speaking
     */
    fun isSpeaking(): Boolean {
        return tts?.isSpeaking == true
    }
    
    /**
     * Check if Tamil language is available
     */
    fun isTamilLanguageAvailable(): Boolean {
        return isTamilAvailable
    }
    
    /**
     * Check if TTS is initialized
     */
    fun isReady(): Boolean {
        return isInitialized
    }
    
    /**
     * Get list of available voices for Tamil
     */
    fun getAvailableVoices(): List<String> {
        return tts?.voices?.filter { 
            it.locale.language == "ta" 
        }?.map { 
            it.name 
        } ?: emptyList()
    }
    
    /**
     * Try to find and set a high quality Tamil voice
     */
    private fun setHighQualityTamilVoice() {
        val voices = tts?.voices ?: return
        
        // Priority: 1. High quality Tamil voice, 2. Any Tamil voice, 3. Default
        val highQualityTamilVoice = voices.find { 
            it.locale.language == "ta" && it.quality >= android.speech.tts.Voice.QUALITY_HIGH 
        } ?: voices.find { 
            it.locale.language == "ta" 
        }
        
        highQualityTamilVoice?.let {
            tts?.voice = it
            Log.d(TAG, "Set Tamil voice: ${it.name}, quality: ${it.quality}")
        }
    }

    /**
     * Set a specific voice by name
     */
    fun setVoice(voiceName: String): Boolean {
        val voice = tts?.voices?.find { it.name == voiceName }
        return if (voice != null) {
            tts?.voice = voice
            true
        } else {
            false
        }
    }
    
    /**
     * Release TTS resources
     * Call this when done using TTS
     */
    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }
}
