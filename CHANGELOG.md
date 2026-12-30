# Changelog

## 2.1 (development)
- Local email address suggestions from two characters, explicit selection, privacy controls and clearing.
- Long-press period preselects the language-appropriate question mark; drag selects other marks.
- English shift symbol row and selectable Classic or familiar phone-style keyboard layout; alternate symbols in the familiar English layout.
- Optional word-at-a-time Backspace hold and repeat; left drag previews a word count and deletes on release; ordinary tap still removes a character or undoes autocorrection. Password and numeric inputs retain character deletion.

- Explicit wrong-layout suggestions when the converted word exists in the other dictionary.
- Explicit formatting suggestions for card-shaped numbers, Iranian mobile numbers and IBAN-shaped strings (no account validation or storage).
- Forget individual learned words and associated context/corrections.
- Password-encrypted local backup and restore of learned counts, shortcuts, emails and keyboard preferences (Android document picker; AES-GCM; no automatic cloud backup).
- Pending: reliable mixed-language dictation (the current TinyASR API supports one language per session), adaptive touch learning beyond existing correction memory, expanded clipboard history, search/replace, and automatic dictation punctuation.
- Host tests and syntax parsing only; signed upgrade and physical device acceptance are pending.

## 2.0
- Public open-source release for the official GitHub repository.
- Checked GitHub Releases updater: approximate 24-hour automatic checks, manual checks, optional notification and explicit download/install.
- Stable version and exact asset validation, HTTPS, SHA-256, same application ID and signing certificate, monotonic Android versionCode.
- Retains all previous local features and settings; versionCode 9.

## 1.0.4
- Temporary audio focus and explicit media PAUSE fallback while dictating, without changing system or Bluetooth volume.
- Optional pause-media setting; resume handled by the player (fallback may need manual Play).

## 1.0.3
- Fast overlapping two-thumb taps, safer spacebar gesture, background ranking, debounced suggestions, periodic persistence off the UI thread.

## 1.0.2
- Remembered numeric keypad choice and digit script, local typo/correction memory and single FaBoard input-method label.

## 1.0.1 / 1.0
- Direct inline offline voice typing; themes, Persian/English keyboard, emoji, glide, personal dictionary and contextual prediction; diacritic/alternative popup and long-press shortcuts.

