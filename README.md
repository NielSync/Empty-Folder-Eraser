# Empty Folder Eraser

A native Android app (Kotlin + Jetpack Compose) that scans device storage for
folders that hold nothing at all and deletes them in one tap. Files are never
touched — only folders that are verified empty at the moment of deletion.

![Kotlin](https://img.shields.io/badge/Kotlin-2.2.20-7F52FF?logo=kotlin)
![Material 3](https://img.shields.io/badge/Material-Design%203-2E6FE8)

## Features

- **Material You UI** — Jetpack Compose with Material 3. The color theme
  follows Android 12+ dynamic (Monet) wallpaper colors automatically — there
  is no toggle — and light/dark follows the OS setting.
- **No splash screen** — launches straight into the first frame over a plain
  background color matching the app surface.
- **Fast scanning** — the recursive scan runs on `Dispatchers.IO` with live
  progress (folders checked / empty found) and instant cancel.
- **Safe deletion** — every folder is re-validated right before deletion
  (still empty, still under the scan root, no excluded name in its path);
  nested selections are deleted children-first.
- **Exclusions** — built-in protected names (`Android`, `LOST.DIR`,
  `$RECYCLE.BIN`, `System Volume Information`) plus user-defined ones,
  persisted between runs.
- **Tiny** — ~1 MB release APK (R8-minified, resource-shrunk, no native libs,
  vector-only icons). The adaptive launcher icon ships a monochrome layer for
  Android 13+ themed icons.

## Building

Requires JDK 17 and an Android SDK (API 36).

```sh
./gradlew assembleDebug      # debug APK
./gradlew assembleRelease    # minified release APK (debug-signed)
```

APKs land in `app/build/outputs/apk/<variant>/`.

The Android `versionCode` is derived automatically from `appVersion` in
`app/build.gradle.kts` (1.2.3 → 10203) — bumping the version there is the
only change needed for a release.

## Building on GitHub

No local toolchain needed — GitHub Actions builds the APKs:

- **Debug APK on every push to `main`**: open the run on the **Actions** tab
  and download `app-debug` from the **Artifacts** section. Also startable
  manually via **Actions → CI → Run workflow**.
- **Releases**: push a version tag and a GitHub Release with the release APK
  is published automatically:
  `git tag v1.2.4 && git push origin v1.2.4`
  (or **Releases → Draft a new release** in the web UI). The workflow fails
  if the tag does not match `appVersion` in `app/build.gradle.kts`.

## Storage access

The app requests **All files access** (`MANAGE_EXTERNAL_STORAGE`) on
Android 11+ and uses the legacy runtime storage permissions on Android 8–9
(`requestLegacyExternalStorage`).

## License

[MIT](LICENSE).
