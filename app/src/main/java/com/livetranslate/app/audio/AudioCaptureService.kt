package com.livetranslate.app.audio

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.livetranslate.app.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Shared hub emitting 16 kHz float audio chunks and live device/VU status
 * from the foreground microphone service to the ASR pipeline and UI.
 */
object AudioCaptureBus {
    private val _audioStatus = MutableStateFlow(AudioInputStatus())
    val audioStatus: StateFlow<AudioInputStatus> = _audioStatus.asStateFlow()

    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _pcmFloatChunks = MutableSharedFlow<FloatArray>(extraBufferCapacity = 64)
    val pcmFloatChunks: SharedFlow<FloatArray> = _pcmFloatChunks.asSharedFlow()

    @Volatile
    var currentPreference: AudioInputPreference = AudioInputPreference.AUTO_USB_FIRST

    internal fun updateStatus(status: AudioInputStatus) {
        _audioStatus.value = status
    }

    internal fun setCapturing(active: Boolean) {
        _isCapturing.value = active
    }

    internal fun emitChunk(samples: FloatArray) {
        _pcmFloatChunks.tryEmit(samples)
    }
}

class AudioCaptureService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var captureJob: Job? = null
    private lateinit var audioManager: AudioManager
    private var deviceCallback: AudioDeviceCallback? = null

    @Volatile
    private var restartRequested = false

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        createNotificationChannel()
        registerDeviceMonitor()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val prefName = intent.getStringExtra(EXTRA_PREFERENCE)
                if (prefName != null) {
                    AudioCaptureBus.currentPreference =
                        runCatching { AudioInputPreference.valueOf(prefName) }
                            .getOrDefault(AudioInputPreference.AUTO_USB_FIRST)
                }
                startForegroundWithNotification()
                startAudioLoop()
            }
            ACTION_UPDATE_PREF -> {
                val prefName = intent.getStringExtra(EXTRA_PREFERENCE)
                if (prefName != null) {
                    AudioCaptureBus.currentPreference =
                        runCatching { AudioInputPreference.valueOf(prefName) }
                            .getOrDefault(AudioInputPreference.AUTO_USB_FIRST)
                    restartRequested = true
                }
            }
            ACTION_STOP -> {
                stopAudioLoop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopAudioLoop()
        deviceCallback?.let { audioManager.unregisterAudioDeviceCallback(it) }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun registerDeviceMonitor() {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                if (addedDevices.any { isUsbInput(it) }) {
                    restartRequested = true
                }
                refreshStaticDeviceStatus()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                if (removedDevices.any { isUsbInput(it) }) {
                    restartRequested = true
                }
                refreshStaticDeviceStatus()
            }
        }
        deviceCallback = callback
        audioManager.registerAudioDeviceCallback(callback, null)
        refreshStaticDeviceStatus()
    }

    private fun refreshStaticDeviceStatus() {
        val inputs = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        val usbDevice = inputs.firstOrNull { isUsbInput(it) }
        val prev = AudioCaptureBus.audioStatus.value
        AudioCaptureBus.updateStatus(
            prev.copy(
                isUsbConnected = usbDevice != null,
                activeSourceLabel = when {
                    AudioCaptureBus.currentPreference == AudioInputPreference.PHONE_MIC -> "Phone Mic"
                    usbDevice != null -> "USB-C: ${usbDevice.productName ?: "Audio Adapter"}"
                    AudioCaptureBus.currentPreference == AudioInputPreference.FORCE_USB -> "Waiting for USB-C..."
                    else -> "Phone Mic"
                }
            )
        )
    }

    private fun startAudioLoop() {
        if (captureJob?.isActive == true) {
            restartRequested = true
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            AudioCaptureBus.updateStatus(
                AudioCaptureBus.audioStatus.value.copy(
                    errorMessage = "Microphone permission is required."
                )
            )
            stopSelf()
            return
        }

        AudioCaptureBus.setCapturing(true)
        captureJob = serviceScope.launch {
            while (isActive) {
                restartRequested = false
                runSingleCaptureSession()
                if (!restartRequested) break
            }
            AudioCaptureBus.setCapturing(false)
        }
    }

    private fun runSingleCaptureSession() {
        val inputs = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        val usbDevice = inputs.firstOrNull { isUsbInput(it) }
        val builtinMic = inputs.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }
        val pref = AudioCaptureBus.currentPreference

        if (pref == AudioInputPreference.FORCE_USB && usbDevice == null) {
            AudioCaptureBus.updateStatus(
                AudioInputStatus(
                    activeSourceLabel = "Waiting for USB-C...",
                    isUsbConnected = false,
                    isUsingUsb = false,
                    errorMessage = "No USB-C audio input detected. Plug in adapter or switch to Auto/Mic."
                )
            )
            Thread.sleep(500)
            return
        }

        val targetDevice: AudioDeviceInfo? = when (pref) {
            AudioInputPreference.AUTO_USB_FIRST -> usbDevice ?: builtinMic
            AudioInputPreference.FORCE_USB -> usbDevice
            AudioInputPreference.PHONE_MIC -> builtinMic
        }
        val usingUsb = targetDevice != null && isUsbInput(targetDevice)

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(CHUNK_SAMPLES * 4)

        val audioSource = if (usingUsb) {
            MediaRecorder.AudioSource.UNPROCESSED
        } else {
            MediaRecorder.AudioSource.VOICE_RECOGNITION
        }

        var recorder: AudioRecord? = null
        try {
            recorder = AudioRecord.Builder()
                .setAudioSource(audioSource)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .build()

            if (targetDevice != null) {
                recorder.setPreferredDevice(targetDevice)
            }

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                AudioCaptureBus.updateStatus(
                    AudioCaptureBus.audioStatus.value.copy(
                        errorMessage = "Unable to initialize audio input."
                    )
                )
                return
            }

            recorder.startRecording()
            val label = if (usingUsb) {
                "USB-C: ${targetDevice?.productName ?: "Audio Adapter"}"
            } else {
                "Phone Mic"
            }

            val shortBuffer = ShortArray(CHUNK_SAMPLES)
            while (!restartRequested && AudioCaptureBus.isCapturing.value) {
                val read = recorder.read(shortBuffer, 0, shortBuffer.size)
                if (read > 0) {
                    val metrics = AudioLevelAnalyzer.analyze(shortBuffer, read)
                    val floats = FloatArray(read) { idx -> shortBuffer[idx] / 32768.0f }
                    AudioCaptureBus.emitChunk(floats)
                    AudioCaptureBus.updateStatus(
                        AudioInputStatus(
                            activeSourceLabel = label,
                            isUsbConnected = usbDevice != null,
                            isUsingUsb = usingUsb,
                            rmsNormalized = metrics.rmsNormalized,
                            dbFs = metrics.dbFs,
                            isClipping = metrics.isClipping,
                            errorMessage = null
                        )
                    )
                } else if (read < 0) {
                    break
                }
            }
        } catch (se: SecurityException) {
            AudioCaptureBus.updateStatus(
                AudioCaptureBus.audioStatus.value.copy(
                    errorMessage = "Microphone permission denied: ${se.message}"
                )
            )
        } catch (t: Throwable) {
            AudioCaptureBus.updateStatus(
                AudioCaptureBus.audioStatus.value.copy(
                    errorMessage = "Audio error: ${t.message}"
                )
            )
        } finally {
            runCatching { recorder?.stop() }
            runCatching { recorder?.release() }
        }
    }

    private fun stopAudioLoop() {
        AudioCaptureBus.setCapturing(false)
        restartRequested = false
        captureJob?.cancel()
        captureJob = null
        AudioCaptureBus.updateStatus(
            AudioCaptureBus.audioStatus.value.copy(
                rmsNormalized = 0f,
                dbFs = -60f,
                isClipping = false
            )
        )
    }

    private fun isUsbInput(device: AudioDeviceInfo): Boolean {
        return device.isSource && (
            device.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                device.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET
            )
    }

    private fun startForegroundWithNotification() {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("LiveTranslate Active")
            .setContentText("Listening for English speech to translate into Tamil")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Live Audio Capture",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps live interpreter audio capture active."
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val SAMPLE_RATE = 16000
        private const val CHUNK_SAMPLES = 1600 // 100 ms
        private const val CHANNEL_ID = "live_translate_capture"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.livetranslate.app.action.START_CAPTURE"
        const val ACTION_STOP = "com.livetranslate.app.action.STOP_CAPTURE"
        const val ACTION_UPDATE_PREF = "com.livetranslate.app.action.UPDATE_PREF"
        const val EXTRA_PREFERENCE = "extra_preference"

        fun start(context: Context, preference: AudioInputPreference) {
            val intent = Intent(context, AudioCaptureService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PREFERENCE, preference.name)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun updatePreference(context: Context, preference: AudioInputPreference) {
            val intent = Intent(context, AudioCaptureService::class.java).apply {
                action = ACTION_UPDATE_PREF
                putExtra(EXTRA_PREFERENCE, preference.name)
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, AudioCaptureService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
