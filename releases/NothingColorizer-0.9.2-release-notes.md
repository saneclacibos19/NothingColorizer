# 0.9.2 — safer APK updates

- The updater now checks the package name, signing certificate, release tag and increasing version code before handing an APK to either installer. Only the matching release asset is selected.
- Downloads stream to private storage. Interrupted downloads no longer replace the last verified file. Root installs use standard input instead of a shared temporary path.
- Download failures are shown after an automatic update starts.

Install `NothingColorizer-0.9.2.apk` over 0.9.1. Both builds retain the previous Android debug signing key. Restart SystemUI and Launcher once after updating. These checks apply to updates made from 0.9.2 onward.
