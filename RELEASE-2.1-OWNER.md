# Owner release procedure (FaBoard 2.1)

The development branch runs compile and host checks using a temporary test signer; that APK is not an update and is never published. The official release workflow is manual, on main only, and validates the original certificate before publishing.

1. Keep the original FaBoard JKS and passwords on a trusted machine. Do not paste them into issues, source, PRs, or chat.
2. Configure these encrypted GitHub Actions repository secrets in Settings → Secrets and variables → Actions: FABOARD_KEYSTORE_B64 (base64 of original JKS), FABOARD_STORE_PASS, FABOARD_KEY_PASS. For a trusted computer with GitHub CLI and Java keytool, run `bash tools/configure_release_secrets.sh /path/to/original.jks`; it verifies the certificate and reads passwords without echo.
3. Once code verification succeeds and changes have merged into main, open Actions → Publish verified and signed FaBoard release → Run workflow, select main, enter PUBLISH.
4. The workflow tests, builds, verifies certificate, package, code/name and alignment before creating the release. It refuses to overwrite an existing tag. It publishes the signed APK, source archive with pinned models and checksums to GitHub Releases.
5. Open FaBoard 2.0 → settings → App update → manual check. Download and approve installation. Confirm retained learned words, email suggestions, preferences and shortcut entries. Do not uninstall if Android rejects the signature.
6. Test the new phone features and voice mode on-device. Phrase-level offline language detection is experimental, does not guarantee code switching inside a phrase, and can be disabled. The normal live single-language path is preserved.

The JKS is never committed, copied to a release asset, or printed. Restrict who can modify Actions workflows and use the release secrets.
