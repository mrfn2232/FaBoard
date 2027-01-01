# Changelog

## 2.1.7
- Expand local exact voice spellings with curated technical, IT, civil engineering, office and daily English aliases; retain Persian ordinary words.
- Support exact multiword aliases across spaces and ZWNJ, and search the spelling list in Persian or English.
- Upgrade the saved dictionary format without restoring removed old entries or overriding user custom spellings. No new speech model.

## 2.1.6
- Keep Persian v2 bundled; make legacy English/Persian and Spanish downloadable and removable, retaining existing extracted model files.
- Remove optional paragraph formatting and cached paragraph model.
- Local editable exact-word English spelling substitutions for mixed Persian dictation; includes a small default list and encrypted backup support.

## 2.1.5
- Bundle the pinned upstream TinyASR Persian v2 model for embedded English words; retain the previous bilingual model as an option.
- Download and manage the Spanish voice model separately, validate the exact upstream Git blob, and switch FA/EN/ES independently of keyboard layout.
- Preserve offline streaming and personal learning; advanced Persian mode replaces phrase-level automatic language detection while enabled.

## 2.1.4
- Browse, search and selectively remove learned words, two/three-word contexts, corrections and saved email addresses without clearing the entire dictionary.
- Optional automatic dictation stop after 5, 8, 15 or 30 seconds of quiet; manual remains default.
- Experimental offline paragraph formatting in single-language dictation with the pinned upstream TinyASR TinyPar model (Apache-2.0).

## 2.1.3
- Respect IME insets on Android 15+ and reveal the focused dictionary edit box.
- Enable explicit glide in ordinary NO_SUGGESTIONS text fields, recognize fast DOWN/UP swipes and preserve the first gesture during dictionary warmup.
- Automatically publish a verified signed release when a new version is merged into main.

## 2.1.2
- Fit whole emoji glyphs and never clip the last toolbar key; show more via the always-visible menu.
- Enlarge Enter and its adjacent key, reduce Space; center keypad zero below eight.
- Tap clipboard to paste immediately, hold for the existing tools.
- Coalesce stale prediction jobs and reuse one editor text snapshot; shorten suggestion debounce; avoid reconstructing voice controls on every partial transcription.

## 2.1.1
- Preserve live streaming dictation when automatic language detection is enabled; re-decode only if the detected language differs, and keep the live phrase when replay is empty.
- Preserve the manually typed email draft through editor submission, clearing and input transitions; support dedicated email fields with normal dictionary suggestions disabled. Keep password and no-personalized-learning exclusions.


## 2.1 (development)
- Local email address suggestions from two characters, explicit selection, privacy controls and clearing.
- Long-press period preselects the language-appropriate question mark; drag selects other marks.
- English shift symbol row and selectable Classic or familiar phone-style keyboard layout; alternate symbols in the familiar English layout.
- Optional word-at-a-time Backspace hold and repeat; left drag previews a word count and deletes on release; ordinary tap still removes a character or undoes autocorrection. Password and numeric inputs retain character deletion.

- Explicit wrong-layout suggestions when the converted word exists in the other dictionary.
- Explicit formatting suggestions for card-shaped numbers, Iranian mobile numbers and IBAN-shaped strings (no account validation or storage).
- Forget individual learned words and associated context/corrections.
- Password-encrypted local backup and restore of learned counts, shortcuts, emails and keyboard preferences (Android document picker; AES-GCM; no automatic cloud backup).
- Optional offline automatic Persian/English language identification using the pinned TinyLID model at speech pauses; manual language switching is available while recording. Phrase-level mode buffers up to ten seconds and is experimental; it does not guarantee individual code-switched words.
- Adaptive adjacent-key correction ranking based on explicit corrections across multiple words; does not move physical keys or silently rewrite known words.
- Opt-in temporary clipboard history (RAM only, max ten entries, fifteen minutes, sensitive-field/content filters).
- Literal search and single replacement in the current compatible Android editor, verified selection before replacement; no document or search terms stored.
- Optional punctuation at confident speech boundaries, preserving engine-provided punctuation.
- Host tests and syntax parsing; signed upgrade and physical device acceptance are pending.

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

