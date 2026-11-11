# Release guide

Built 2026-11-09: versionCode 1, versionName 1.0.0.
- `build_out/fontlab-release.apk` (≈7 MB, rebuilt after the final fixes, R8, v2-signed, cert SHA-256 `4631fedd…c4fb`) – installed and smoke-tested on the vivo.
- `build_out/fontlab-release.aab` (≈6.8 MB) for Play.
- Signing: upload keystore `~/Secrets/fontlab/fontlab-upload.jks`, alias `fontlab`, passwords in `~/Secrets/fontlab/CREDENTIALS.txt`. Back it up; enrol in Play App Signing.

Owner to-do before publishing (not done, not possible from here)
1. Host the privacy policy (PRIVACY.md) and give Play Console its URL + a contact email.
2. Store listing: title, descriptions, screenshots (use `shots/`, re-capture on release build), feature graphic, content rating, data-safety form (answer: no data collected, none shared).
3. Decide on the app icon: the current launcher icon is the simple vector in `res/drawable/ic_launcher_*.xml`.
4. Test on at least one more device / Android version (see TEST_REPORT "not verified").
5. Bump `versionCode` for every upload.
