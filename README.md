# 🧹 Empty Folder Eraser

**Find and delete empty folders on Android in one tap.**

![Version](https://img.shields.io/badge/version-1.2.3-2E6FE8)
![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Release APK](https://img.shields.io/badge/release%20APK-~1%20MB-success)
![License](https://img.shields.io/badge/license-MIT-blue)

Uninstalling apps, moving files around, and syncing clouds leave behind dozens of folders
that hold nothing at all. **Empty Folder Eraser** sweeps them away in seconds — safely,
privately, and in perfect harmony with your wallpaper.

---

## ✨ Features

- 🔍 **One-tap scan** — checks your entire storage and lists every empty folder it finds
- 🗑️ **Safe by design** — a folder is deleted only after being verified empty; your files are never touched
- 🛡️ **Protected folders** — system folders like `Android`, `LOST.DIR` and recycle bins are always off-limits, and you can shield any folder by name
- 🎨 **Material You** — the whole app repaints itself in your wallpaper's colors (Android 12+), with automatic dark mode
- ⚡ **Fast & cancellable** — live progress while scanning; stop any time
- 👀 **You decide** — nothing is deleted automatically: review the list, pick the folders, confirm once
- 📦 **Tiny & private** — about **1 MB**, no ads, no tracking, not even internet access

## 📥 Download

Grab the latest APK from the
[**Releases**](https://github.com/NielSync/Empty-Folder-Eraser/releases/latest) page —
it's about **1 MB** and works on **Android 8.0 and newer**.

1. Download `Empty-Folder-Eraser-<version>.apk`
2. Open it and allow installs from this source if Android asks
3. On first launch, grant **All files access** — the app needs it to see your folders

## 🚀 How to use

1. **Tap Scan** — the app walks your storage and reports what it finds
2. **Review the results** — select everything, or cherry-pick folders
3. **Tap Delete** — confirm once, and the clutter is gone ✨

Folders that become empty during the cleanup show up on the automatic rescan, so one more
tap gets the rest.

## ⚙️ Sensible settings

- 🙈 Skip hidden folders (default) — or include them
- 🏷️ Exclude any folder name from scans and deletes — perfect for folders you deliberately keep empty
- 🔒 Protected system names can never be removed, by you or by accident

## 🛠 Tech stack

Native Android — no cross-platform frameworks, no ad SDKs, just the platform:

| | |
|---|---|
| 🧩 Language | Kotlin |
| 🖌️ UI | Jetpack Compose · Material Design 3 (Material You) |
| ⏱️ Concurrency | Kotlin Coroutines & Flow |
| 💾 Preferences | SharedPreferences |
| 📦 Packaging | R8 minification & resource shrinking → **~1 MB APK** |

Building from source: `./gradlew assembleDebug` (JDK 17 + Android SDK required).

## 📄 License

[MIT](LICENSE) — free to use, modify, and share.
