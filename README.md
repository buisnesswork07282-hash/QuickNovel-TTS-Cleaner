# QuickNovel Local Reader

A personal, offline-first fork of QuickNovel focused on reading books already stored on the device.

## What this fork includes

- Local bookshelf with **Continue Reading**, **All Books**, and the existing reading-status lists.
- EPUB and PDF importing.
- Reading history, saved progress, bookmarks, and the original QuickNovel reading screen.
- **Kokoro LiteRT** offline text-to-speech, with selectable voices.
- **Android System TTS** as a selectable fallback.
- Custom TTS text replacement and unwanted-text filtering. These modify spoken output only; the visible chapter text and saved files remain unchanged.

This fork removes the in-app novel provider browser, provider search, and online novel/chapter downloading. It is intended for books imported or already stored locally.

## Offline TTS

Kokoro is bundled into the APK. The app does not download the model after installation. The build workflow retrieves the pinned upstream model, verifies its SHA-256 checksum, and packages it into the APK.

The Kokoro integration currently targets **Android 9 (API 28) or later** and **arm64-v8a** devices. Because the model is included, the APK is substantially larger than the original QuickNovel APK. On first use, the app copies the model into its private app storage.

Kokoro starts at **1.3x** speaking speed. Speed can be adjusted in 0.1x steps. Android System TTS remains available from the reader's Voice settings.

Model and dependency attribution: [Kokoro LiteRT model notice](KOKORO_TTS_NOTICE.md).

## Build

GitHub Actions runs unit tests and builds the debug APK. When the four release-signing repository secrets are configured, it also builds a signed release APK.

Open the repository's **Actions** tab and select the latest run for the `local-reader-kokoro-redesign` branch. Download the debug or signed release APK from that run's artifacts.

Keep the release keystore and its passwords private and backed up. Do not commit the keystore or secrets to the repository.

## Original project

This fork is based on [LagradOst/QuickNovel](https://github.com/LagradOst/QuickNovel). The original GPL-3.0 license is retained.
