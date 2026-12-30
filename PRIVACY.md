# Privacy policy / سیاست حریم خصوصی

FaBoard performs speech recognition, spelling, word suggestions and personalized learning on the device. The microphone is used only for explicit dictation while the keyboard is active. FaBoard has no account, telemetry, ads, analytics, tracking, server-side speech recognition or cloud language model.

Audio recordings and complete message history are not saved or transmitted. The model files, preferences, manually defined dictionary phrases, limited local word/context/correction counts, recent emoji, and explicitly pinned clipboard items are stored in Android app-private storage; system backup is disabled. When enabled, up to 100 manually typed, completed email addresses can be remembered locally for explicit suggestions; no surrounding message text is saved. Email memory has its own toggle and clear button. Learning is disabled in recognized sensitive fields and can be turned off and cleared in the settings/dictionary. Imported text is processed locally after explicit user input and is not stored as a complete document. Clipboard access is limited to the clipboard tools, and Android-flagged sensitive clips are not shown/pinned.

The only outbound network feature is update checking and user-requested update downloads. In the default configuration Android periodically requests the official public GitHub Releases endpoint for mrfn2232/FaBoard; GitHub may receive ordinary request metadata such as IP address, request time and the generic FaBoard user-agent. No dictated text, typed text, personal dictionary, audio or identifiers are included. Downloads are limited to official HTTPS GitHub release assets. Automatic checking can be disabled; manual checks remain available. Notifications are optional and local. Android requests user confirmation for every installation. See GitHub's privacy statement for how GitHub handles requests.

## مجوزها
- میکروفون: فقط برای دیکتهٔ درخواستی کاربر.
- اینترنت و وضعیت شبکه: فقط برای بررسی و دانلود به‌روزرسانی.
- زمان‌بندی بعد از راه‌اندازی: حفظ برنامهٔ بررسی دوره‌ای.
- اعلان: خبر نسخهٔ جدید، با اختیار کاربر.
- درخواست نصب بسته: نمایش نصب‌کنندهٔ اندروید برای APK تأییدشده، با تأیید کاربر.

صدای میکروفون، متن تایپ‌شده، دیکشنری و اطلاعات شخصی به GitHub ارسال نمی‌شوند. بررسی خودکار نسخه قابل غیرفعال‌کردن است. برای استفادهٔ عادی، اتصال اینترنت لازم نیست.


An explicit encrypted backup can include learned word/context counts, manually defined phrases, learned email addresses and keyboard preferences. The user chooses the destination via Android and supplies a password; the app does not upload backups. Restoring replaces these categories. Clipboard pins and update metadata are excluded. Identifier-format suggestions are computed from the current editor and never persisted by this feature.

Optional recent clipboard history is held only in RAM for up to 15 minutes, with sensitive-field, Android-sensitive-clip, identifier and keyword filters; it is off by default and is never included in backups. Find/replace operates on the current compatible editor only and does not store queries. Optional language detection buffers at most ten seconds of raw audio in RAM and runs TinyLID locally.
