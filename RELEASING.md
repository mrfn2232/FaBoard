# Maintainer release guide

Official public repository: mrfn2232/FaBoard.

## Release contract

1. Increase both Android versionName (stable numeric major.minor or major.minor.patch, without a v) and versionCode in app/src/main/AndroidManifest.xml; never reuse or decrease versionCode. Version 2.0 uses code 9. For example 2.0.1 can use code 10.
2. Update version docs and in-app display as needed. Run tools/test_host.sh and build with the original private signing identity. Do not commit a keystore or password. Back up the original private key offline and restrict access. Earlier local key copies used for development should be treated as sensitive; use a strong keystore password for production while preserving the same signing certificate for upgrades.
3. Verify APK with apksigner verify --verbose --print-certs; check it has the official package name ir.parsvoice.ime and expected versionCode. Preserve the official signer fingerprint if releasing an upgrade.
4. Push the complete corresponding source (including asset licenses and bundled models, or their reproducible source locations) to the repository. Publish a stable, non-draft, non-prerelease GitHub Release with tag v<versionName> (e.g. v2.0).
5. Attach exactly FaBoard-v<versionName>-arm64.apk to the release. Use GitHub Release assets, not a source code ZIP as the APK. GitHub supplies the asset's SHA-256 digest; the updater rejects assets without the digest. An additional source archive and SHA256SUMS.txt are recommended. Mark the new release latest.
6. Open the app on a test device with the previous release, check for updates, verify notification/metadata, approve download and installation, and verify settings and personal dictionary remain.

The app requests the public /repos/mrfn2232/FaBoard/releases/latest endpoint. The application does not need or embed GitHub credentials; it only supports the fixed official download URLs and GitHub's release asset redirects. Do not replace the APK of an already-published release; publish a new tag/versionCode instead.

Android may defer periodic jobs under Doze, network restrictions, or battery policy. Routine update checks do not download APKs and do not access keyboard input or learned data. Installation is user-confirmed.

## Initial publication with GitHub CLI

Sign in on the maintainer's own computer using gh auth login (account mrfn2232). From the source root, first verify no secrets are present, then commit the source directory and push to the public repo. For a new repository:
~~~bash
git init -b main
git add .
git commit -m "FaBoard 2.0 — first public release"
gh repo create mrfn2232/FaBoard --public --source . --remote origin --push
gh release create v2.0 /path/to/FaBoard-v2.0-arm64.apk /path/to/FaBoard-v2.0-Source.zip --repo mrfn2232/FaBoard --title "FaBoard 2.0" --notes-file RELEASE_NOTES.md --latest
~~~
When a repository already exists, clone it first and integrate the source into that checkout; do not force-push. GitHub supports the bundled model size via Git. The APK belongs in the release assets, not in repository history.
