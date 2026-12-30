# FaBoard 2.1 (development)

**A privacy-first Persian and English keyboard for Android with fully offline, on-device voice typing.**

[فارسی](README-fa.md) · [GitHub Releases](https://github.com/mrfn2232/FaBoard/releases) · [Privacy](PRIVACY.md) · [Changes](CHANGELOG.md)

FaBoard is a native Android input method powered by TelegramMessenger's TinyASR speech recognition model. Dictation, suggestions, spelling correction and personal learning all work without an internet connection. Internet access is used only for optional update checks and for downloads explicitly started by the user.

## Features

| Area | What FaBoard offers |
|---|---|
| Voice typing | Offline Persian/English speech recognition, live text in the current editor, no separate confirmation dialog, automatic finalization, Bluetooth/media pause during dictation |
| Keyboard | Native Persian and English layouts, fast two-thumb tapping, optional number row, separate numeric keypad, Persian/Latin digits, emoji row and categorized picker |
| Smart typing | Swipe/glide typing, prefix suggestions, conservative reversible autocorrection, local next-word predictions, English automatic capitalization, double-space punctuation |
| Personal dictionary | Multiple phrase expansions per shortcut, word learning, nearby spelling suggestions, remembered accepted/rejected corrections, explicit import of previous text |
| Symbols | Two symbol pages, half-space (ZWNJ), press-and-hold period for Persian/Arabic diacritics and punctuation, single-alternative holds such as ا → آ, emoji, cursor motion by sliding the spacebar |
| Appearance | Green, blue, black and white palettes; light/dark/system modes; adjustable key height, font size, keyboard width and left/right/center alignment; optional sound and haptics |
| Clipboard | Current clipboard, cut/copy/paste and up to eight explicitly pinned items; sensitive clips are not previewed or pinned |
| Updates | Daily (approximately every 24 hours) GitHub Releases check, manual check, optional Android notification, explicit verified APK download and Android installation confirmation |

## Installation

1. Download the ARM64 APK from [Releases](https://github.com/mrfn2232/FaBoard/releases/latest) and open it on your phone.
2. Open FaBoard, grant microphone permission, enable FaBoard in Android's keyboard settings, and select it.
3. In any supported text field, tap the bottom-left microphone, speak and watch the words appear directly in the editor. Tap the microphone again to finish. Use the globe to change Persian/English; hold it to select another keyboard.
4. Find appearance, typing, personal dictionary, audio pause, and update settings inside the app.
5. For updates, open **Update app** (به‌روزرسانی برنامه). Enable notifications if desired. The app only contacts the official repository when checking releases. Tap download and install to approve a newer APK; Android may request permission to install from FaBoard and presents a confirmation. You may disable automatic checks and still check manually.

**Requirements:** Android 8.0 or newer (API 26+), ARM64 (arm64-v8a). Target/compile SDK 35. Install over earlier FaBoard/ParsiGoy builds with the same signing certificate to retain data. Different signing certificates are rejected; do not uninstall your current keyboard just to bypass an update error.

## Usage notes

- Dedicated keypad: tap 123 then 1234; use !?# to return to symbols and ا‌ب‌پ/ABC to return to letters. Your last choice and digit script remain saved.
- Add a shortcut such as «خانه» with one or more phrases in Personal dictionary. Select the correct suggestion; phrases are not auto-inserted.
- Auto-correction is conservative; if applied, immediate Backspace restores the original. Late results are discarded rather than modifying later typed text. Glide recognition is geometric, not a proprietary neural keyboard model.
- Press and hold the period key for marks; slide and release or tap a mark. A regular tap inserts a period. Hold a key with a single alternative to insert the alternative directly.
- Source-player support determines media pause/resume behavior. The phone/car's volume is never modified. A player paused by the media-button fallback may require manual Play. Dictation is not available in recognized password/numeric fields.
- Dictation sessions are limited to five minutes; closing the keyboard or changing the editor stops recording, preserving text already committed. Unrecognized speech may be lost. Editors must support surrounding-text reads for safe live revisions.
- Android scheduling, battery saver, network availability and notification permissions affect the update-check timing. No exact alarm or background installation is used.

## Privacy

No accounts, analytics, tracking, advertising, cloud speech or cloud language models. Audio is processed in memory and never uploaded or stored. Full message history is not retained. Settings, extracted model files, recent emoji, manually pinned clips, user-defined phrases, bounded word counts (8,000 words; 18,000 pairs; 16,000 triples; 2,500 explicit correction preferences) remain on-device. Learning is disabled in recognized sensitive/private fields, and can be disabled and cleared. See [PRIVACY.md](PRIVACY.md).

Update checks use only the public GitHub Releases API; HTTPS APK downloads are limited to GitHub release hosts and occur only by user request. The app validates the stable version tag, exact release asset URL, size, SHA-256 digest, application ID, newer Android versionCode and matching installed APK signer before opening the system installer.

## Build and verify

The GitHub checkout contains the Android Java/JNI app, the upstream Rust engine, dictionaries, licenses and host tests. The release source ZIP also includes both compressed model assets. For a GitHub checkout, fetch the exact pinned, SHA-256-verified models using `python3 tools/fetch_models.py` before building. No Gradle dependency is required. Use Linux x86_64 with JDK 17+, Android SDK platform 35, build-tools 35.0.0, NDK r27c (27.2.12479018), zip, bash and Rust stable.

~~~bash
python3 tools/fetch_models.py
rustup target add aarch64-linux-android
export ANDROID_SDK_ROOT=/path/to/sdk
export ANDROID_NDK_HOME="$ANDROID_SDK_ROOT/ndk/27.2.12479018"
export PARSVOICE_KEYSTORE=/private/path/to/signing-keystore
export FABOARD_KEY_ALIAS=parsvoice
# Set FABOARD_STORE_PASS and FABOARD_KEY_PASS securely in your environment.
./build.sh
~~~

Output: build/out/FaBoard-v2.1-arm64.apk. Optional ANDROID_JAR, ANDROID_BUILD_TOOLS, NDK_HOST_TAG, ECJ_JAR if needed. Signing secrets are never included in source or APK archives. Independently built APKs signed with a different key cannot update an official installed build. See [RELEASING.md](RELEASING.md) for publication and the update asset contract.

Tests in tests/ cover correction, learning, glide, number modes, alternatives, live dictation, rapid touch, media interruption and update release validation. Use tools/test_host.sh with a JDK. Host tests do not guarantee every Android editor/phone works; the previous version's Bluetooth media pause was confirmed by the project owner on a real phone. In-app download/install and daily scheduling still require a real-phone test against a published newer release.

## Credits and licenses

- FaBoard source: GPL-3.0-or-later; [LICENSE](LICENSE).
- TinyASR engine: [dkaraush/tinyasr](https://github.com/dkaraush/tinyasr), commit 39021c5372df3d311c9968583c60331e03ab097b. Upstream Rust engine and C headers in vendor/tinyasr.
- Quantized model and Silero VAD: [TelegramMessenger/TinyASR](https://huggingface.co/TelegramMessenger/TinyASR/tree/7a22af6ecb5b28aab96afb92be6b528b079a4d7d/models) (GPL-3.0-or-later; Silero VAD notice included).
- Word frequency data: [FrequencyWords](https://github.com/hermitdave/FrequencyWords), adapted under CC BY-SA 4.0. Attribution and license files are in licenses/.
- Model SHA-256:
  - en-fa.tzf.gz: 026ec5da9f9eede7619f2c18e1fe2766a389dd6368f998572d2edc7cb9e36411
  - silero_vad.onnx.gz: 4f4fd094f7d05a852d037c5c190c91fd2c0b87047f4f788da63ad7322e7fbc13

FaBoard is an independently developed project; it is not affiliated with Telegram, Google, or Gboard.


### New in 2.1
Choose Classic or familiar phone-style layout in Settings. Hold Backspace for a word, or swipe it left to preview a count and release to delete. Turn word deletion off to restore character repeats. Password/numeric fields keep ordinary character deletion. Email suggestions are local and optional.
