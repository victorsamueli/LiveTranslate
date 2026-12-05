# LiveTranslate — English-to-Tamil Interpreter Teleprompter

A distraction-free Android teleprompter app built for live human interpreters listening to English audio silently over headphones while translating aloud into a separate Bluetooth broadcast mic for a Tamil-speaking audience. Tested for **Pixel 10a** and compatible with **any `arm64-v8a` Android 10+ phone** (Samsung, OnePlus, Xiaomi, Motorola, Pixel, etc.).

## Features

- **USB-C Audio Input + Phone Mic Fallback:** Automatically switches to a connected USB-C audio adapter (`AudioDeviceCallback`) so you can split a 3.5 mm headphone jack silently into your Pixel 10a, with a live dBFS VU & clipping meter.
- **Offline Streaming English ASR:** Powered by **Sherpa-ONNX** (`zipformer2` Int8 quantized, ~73 MB downloaded on first run) so the APK stays compact and runs completely offline on-device.
- **Hybrid English → Tamil Translation:**
  - **Offline Mode (Default):** **Google ML Kit On-Device Translation (`en → ta`, ~30 MB)**—zero API keys, zero internet required.
  - **Hybrid / Online Mode:** Optional **Gemini API** (Google AI Studio free tier, no credit card required; default `gemini-3.5-flash-lite`) for natural spoken Tamil phrasing, with automatic fallback to offline ML Kit if internet drops or rate-limits occur.
- **Teleprompter UI:** High-contrast dark theme with compact muted English context above large, adjustable Tamil text (`18sp–44sp`), `Freeze Scroll`, and `Keep Screen On`.

## Hardware Wiring (Zero Room Noise)

1. Plug a **3.5 mm TRS Y-splitter** (1 Male → 2 Female) into your English audio jack.
2. Connect **your headphones** to Branch 1 for direct zero-latency listening.
3. Connect Branch 2 into a **USB-C Audio Interface / Sound Card with Mic/Line-In** plugged into your Pixel 10a (if using a TRRS headset mic adapter instead of a dedicated line-in card, use a line-to-mic attenuator or keep source volume low and verify the VU bar does not show `CLIPPING!`).
4. Keep speaking into your existing **Bluetooth broadcast microphone** as usual.

## Installing on Android (Pixel 10a & Any Android 10+ Phone)

1. Open [Releases](https://github.com/victorsamueli/LiveTranslate/releases) on your phone's browser and download `LiveTranslate-arm64-debug.apk`.
2. Allow **Install unknown apps** when prompted, then install and open **LiveTranslate**.
3. On first launch, tap **Download Offline Models (~103 MB)** once over Wi-Fi.
4. *(Optional)* To use **Hybrid** mode for more natural spoken Tamil, paste a free Google AI Studio Gemini API key in **Settings**.
