# LiveTranslate — Interpreter Companion Buddy

A distraction-free Android companion app built for live human interpreters listening to English speech silently over headphones while interpreting into **Tamil, Malayalam, Telugu, Kannada, or Hindi** on a **Pixel 10a** or any `arm64-v8a` Android 10+ phone.

## Features

- **3 Dedicated Tabs + 2 Live Modes:**
  - **Songs:** Local SQLite songbook for pre-translated lyrics with instant search (title, `#`, tags, English & translated lyrics), in-app Add/Edit, local `.json` import, and one-tap **GitHub URL sync** ([songs_sample.json](songs_sample.json)). Automatically pauses live listening when opened.
  - **Transcript (English-Only Mode):** Full-screen live English transcript using offline **Sherpa-ONNX** (`zipformer2` Int8, ~73 MB downloaded on first launch), skipping translation to save battery and API quota.
  - **Live Translate (Translate Mode):** Compact muted English context above large, adjustable translated text in **Tamil (`ta`), Malayalam (`ml`), Telugu (`te`), Kannada (`kn`), or Hindi (`hi`)** via **ML Kit Offline** (`ta`/`te`/`kn`/`hi`) or **Hybrid Gemini API** (all 5 languages including `ml`).
- **Live Bible Reference Highlighter & Tap-to-Open Verse:** Continuously detects standard (`John 3:16`, `1 Cor 13:4-7`) and spoken ASR references (`John chapter three verse sixteen`, `Psalm twenty three`), highlights only the reference span, and opens the verse in your chosen translated language when tapped (via on-demand offline IRV Bible SQLite packs or online fallback).
- **USB-C Audio Input + Phone Mic Fallback:** Automatically switches to plugged-in USB-C audio adapters (`AudioDeviceCallback`) with a live dBFS VU & clipping meter.
- **Customizable Themes & Community Links:** System / Light / Dark modes, 6 accent color palettes, and direct **GitHub** + **Add a Suggestion** links inside Settings.

## Hardware Wiring (Zero Room Noise)

1. Plug a **3.5 mm TRS Y-splitter** (1 Male → 2 Female) into your English audio jack.
2. Connect **your headphones** to Branch 1 for direct zero-latency listening.
3. Connect Branch 2 into a **USB-C Audio Interface / Sound Card with Mic/Line-In** plugged into your phone (if using a TRRS headset mic adapter instead of a dedicated line-in card, use a line-to-mic attenuator or keep source volume low and verify the VU bar does not show `CLIPPING!`).
4. Keep speaking into your existing **Bluetooth broadcast microphone** as usual.

## Installing on Android

1. Open [Releases](https://github.com/victorsamueli/LiveTranslate/releases) on your phone's browser and download `LiveTranslate-arm64-debug.apk`.
2. Allow **Install unknown apps** when prompted, then install and open **LiveTranslate**.
3. On first launch, tap **Download** to install the offline English ASR (~73 MB) + your active language's ML Kit pack (~30 MB), and optionally download the offline Bible pack in Settings.
4. *(Optional)* Paste a free Google AI Studio Gemini API key in **Settings** for **Hybrid** mode.

## Feedback & Suggestions

Have an idea, songbook request, or bug report? Open an issue at:
https://github.com/victorsamueli/LiveTranslate/issues/new?labels=enhancement&title=Suggestion%3A+
