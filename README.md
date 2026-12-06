# Family Tree

An offline-first Android app (Kotlin, Jetpack Compose, Room) for recording a family tree with
personal details, a visual tree canvas, and privacy-controlled export/import for sharing with relatives.

[![Android CI](https://github.com/Hamid-Iqbal-Khan/family-tree/actions/workflows/android.yml/badge.svg)](https://github.com/Hamid-Iqbal-Khan/family-tree/actions/workflows/android.yml)

## Features

- Guided start ("Add yourself") or an optional demo family you can remove in one tap
- Tree canvas with parent/child branches and spouse bonds, zoom, scroll and TalkBack labels
- Generations worked out automatically from parent links
- **How are we related?** finder with English and Urdu terms (Dada, Phuphi, Mamuzad bhai, Bahu…)
- Upcoming birthdays and death anniversaries for the next 30 days; Hijri (Umm al-Qura) dates on profiles
- Real profile photos (Photo Picker, stored privately and downscaled)
- Per-profile export privacy: **All Details** or **Necessary Only**
- Export as a printable PDF (tree + details), a readable text dossier, or a JSON package
- Import merges by permanent ID: importing the same relative's file twice updates, never duplicates
- Open a `.json` export straight from WhatsApp, Gmail or Files
- Undo after deleting someone; optional fingerprint/PIN app lock
- Offline: no network permission, no analytics SDKs; Android backup covers records and photos

## Download the APK

**[⬇ Latest APK — GitHub Releases](https://github.com/Hamid-Iqbal-Khan/family-tree/releases/latest)**

Every push to `main` runs **Actions → Android CI**, which builds `FamilyTree-<run>-debug.apk`,
publishes it as a GitHub Release (`v<version>-build.<run>`), and also uploads it as a run artifact.

> Debug builds are signed with `app/debug.keystore`, a deliberately public debug-only key committed to
> the repo so every CI build installs as an update over the last one. The debug app id ends in
> `.debug`, so it installs alongside (not over) any store/AI Studio build. Never use this key for
> Play Store releases; configure release signing below for that.

## Build locally

Requirements: Android Studio (Ladybug or newer) or JDK 21 + Android SDK 36.

```bash
./gradlew assembleDebug          # app/build/outputs/apk/debug/
./gradlew testDebugUnitTest      # unit + Robolectric tests
./gradlew recordRoborazziDebug   # also renders screenshots to app/screenshots/
./gradlew connectedDebugAndroidTest  # on a device/emulator
```

## Release signing (optional)

Add these repository secrets (Settings → Secrets and variables → Actions) and CI will also produce a
signed, minified release APK:

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | `base64 -w0 upload.jks` |
| `STORE_PASSWORD` | keystore password |
| `KEY_PASSWORD` | key password |
| `KEY_ALIAS` | key alias (defaults to `upload`) |

Never commit keystores; `*.jks` / `*.keystore` are git-ignored.

## Project layout

```
app/src/main/java/com/hikmat/familytree/
  data/model        FamilyMember entity, export privacy, date helpers
  data/db           Room database + DAO (schema exported to app/schemas)
  data/repository   Transactional save / delete / import with relationship integrity
  data/export       Dossier + JSON export, JSON import parser, FileProvider share
  data/ecom         Store banner catalogue
  ui/               Compose screens, dialogs, tree canvas, ViewModel
```

See [REVIEW.md](REVIEW.md) for the technical review and the changes made in v1.1.0 and v1.2.0.
CI screenshots of the main screens (light and dark) are published to the `ci-screenshots` branch.
