package com.livetranslate.app.audio

enum class AudioInputPreference(val label: String) {
    AUTO_USB_FIRST("Auto (USB-C First)"),
    FORCE_USB("USB-C Only"),
    PHONE_MIC("Phone Mic")
}

data class AudioInputStatus(
    val activeSourceLabel: String = "Phone Mic",
    val isUsbConnected: Boolean = false,
    val isUsingUsb: Boolean = false,
    val rmsNormalized: Float = 0f,
    val dbFs: Float = -60f,
    val isClipping: Boolean = false,
    val errorMessage: String? = null
)
