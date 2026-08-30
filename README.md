# YaVoi

Standalone Xposed module that adds Yandex voice-over translation to the stock
`com.google.android.youtube` application at runtime.

The module does **not** patch, replace, resign, or downgrade the YouTube APK. Vector/LSPosed
loads it into the YouTube process after Zygote starts the app.

## Status

- Module version: `0.1.1-pre`
- Minimum Android version: 8.1 (API 27)
- Xposed API: legacy API 93, compatible with Vector API 100
- Primary target: YouTube `21.34.243` (experimental upstream support)
- Translation defaults: source language auto-detect, target Russian, standard Yandex voices

This is an experimental first build. It compiles as an installable Xposed module; the focused
fingerprint test for `21.34.243` is included in the repository, but a real-device test is still
required because YouTube A/B layouts can differ even between installations of the same version.

`0.1.1-pre` updates active-video detection for the method shape observed on stock YouTube
`21.34.243` and isolates YaVoi's DexKit cache from other NexAlloy-derived modules.

## Installation

1. Install the module APK normally.
2. Open Vector, enable **YaVoi**, and select only **YouTube** as its scope.
3. Force-stop YouTube and start it again. On first launch, wait for the initialization toast to
   disappear.
4. Open a regular video. Tap the new translation icon near the fullscreen button.
5. Long-press the icon to change translation/original volume, voice style, and proxy use.

If the icon does not appear, force-stop YouTube once more and export the Vector/Xposed log before
reporting the problem.

## Design

The project uses DexKit to resolve obfuscated YouTube methods at app startup. Only the hooks needed
for YaVoT are enabled: video ID, duration, playback position, overlay button, playback speed, and
the original audio volume call. The AudioTrack hook checks the resolved YouTube caller so it does
not attenuate YaVoT's own MediaPlayer track.

The application ID is `app.ytvot.vector` and its Android resource package ID is `0x4c`, allowing it
to be installed independently from NexAlloy (`0x4b`).

## Source and attribution

This project is GPL-3.0 and contains/adapts code from:

- [NexAlloy](https://github.com/NexAlloy/NexAlloy), runtime DexKit/Xposed base
- [Morphe Patches](https://github.com/MorpheApp/morphe-patches), extension and fingerprints
- [YaVoT](https://github.com/sashade8-ship-it/morphe-patches-yavot) v1.1.4, Yandex translation
- [DexKit](https://github.com/LuckyPray/DexKit)

Original copyright and Section 7 attribution notices are preserved in the source and under
`vendor/yavot`.
