package com.mrx7014.aivo.core.voice

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

/**
 * Coordinates Android audio focus, headset-unplugged noisy events, and active phone call
 * interruptions for hands-free voice conversations without requiring extra invasive permissions.
 */
class VoiceSessionFocusHelper(
    context: Context,
    private val onPauseRequested: () -> Unit
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val telephonyManager = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    private var focusRequest: AudioFocusRequest? = null
    private var noisyReceiverRegistered = false
    private var callCallbackRegistered = false
    private var api31CallCallback: Any? = null

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                onPauseRequested()
            }
        }
    }

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                onPauseRequested()
            }
        }
    }

    fun isPhoneCallActive(): Boolean {
        val mode = runCatching { audioManager?.mode }.getOrNull()
        return mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION ||
            mode == AudioManager.MODE_RINGTONE
    }

    fun acquire(): Boolean {
        if (isPhoneCallActive()) {
            onPauseRequested()
            return false
        }

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener(audioFocusChangeListener)
            .setAcceptsDelayedFocusGain(false)
            .build()
        focusRequest = req

        val result = runCatching {
            audioManager?.requestAudioFocus(req) ?: AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }.getOrDefault(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)

        registerNoisyReceiver()
        registerCallStateListenerIfPermitted()
        return result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    fun release() {
        focusRequest?.let { req ->
            runCatching { audioManager?.abandonAudioFocusRequest(req) }
        }
        focusRequest = null

        if (noisyReceiverRegistered) {
            runCatching { appContext.unregisterReceiver(noisyReceiver) }
            noisyReceiverRegistered = false
        }

        if (callCallbackRegistered && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val cb = api31CallCallback as? TelephonyCallback
                if (cb != null) telephonyManager?.unregisterTelephonyCallback(cb)
            }
            callCallbackRegistered = false
            api31CallCallback = null
        }
    }

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        runCatching {
            ContextCompat.registerReceiver(
                appContext,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            noisyReceiverRegistered = true
        }
    }

    private fun registerCallStateListenerIfPermitted() {
        if (callCallbackRegistered || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val tm = telephonyManager ?: return
        // Only register if the host OS allows without READ_PHONE_STATE; SecurityException is caught safely
        // and AudioFocus AUDIOFOCUS_LOSS_TRANSIENT still pauses on incoming/active phone calls!
        runCatching {
            val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(state: Int) {
                    if (state != TelephonyManager.CALL_STATE_IDLE) {
                        onPauseRequested()
                    }
                }
            }
            tm.registerTelephonyCallback(ContextCompat.getMainExecutor(appContext), callback)
            api31CallCallback = callback
            callCallbackRegistered = true
        }
    }
}
