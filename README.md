# MAD-2026-Group54

[StrideSet Git Workflow](docs/git-workflow.md)

| Stage | Product Lead | Design Lead | Development Lead | Quality Lead | Handover Date |
|---|---|---|---|---|---|
| 1. Plan | Marten Peljo, Oliver Piir (co-Lead) | Rander Erich Pikkani | Kristo Hark | Patrick Tiit Raal | 16.09.2026 |
| 2. Design | Rander Erich Pikkani| Kristo Hark, Marten Peljo (co-Lead) | Patrick Tiit Raal | Oliver Piir | 11.10.2026 |
| 3. Build | Kristo Hark | Patrick Tiit Raal | Oliver Piir, Rander Erich Pikkani (co-Lead) | Marten Peljo | 19.11.2026 |
| 4. Test & Launch | Patrick Tiit Raal | Oliver Piir | Marten Peljo | Rander Erich Pikkani, Kristo Hark (co-Lead) | 17.12.2026 |

## Install on a phone

1. On an Android phone (8.0 or newer), open the [latest release](https://github.com/tugilane/MAD-2026-Group54/releases/latest) in the browser.
2. Under **Assets**, tap `StrideSet-1.0.0.apk` to download it, then open the downloaded file.
3. If Android asks, allow your browser to install unknown apps. Go back and tap **Install**.

If a Samsung phone blocks the install, turn off **Auto Blocker** in its security settings, install, and turn it on again.

## Run the app from source

StrideSet works offline: no account, API key or server is needed. It runs on Android 8.0 (API 26) or newer.

- **Android Studio:** open the project, choose a phone or emulator and press **Run**. This installs **StrideSet Staging**.
- **Command line:** `./gradlew installDebug` (on Windows `.\gradlew.bat installDebug`).
- **Checks:** `./gradlew testDebugUnitTest lintDebug`.

## Stage 4 documents

[Stage 4 report](docs/stage-4/report4.md) · [Progress and bug log](docs/stage-4/stage-4-progress.md) · [QA results](docs/stage-4/stage-4-qa.md) ·
[Staging and release builds](docs/stage-4/staging-and-release.md) · [Store listing](docs/stage-4/store-listing/listing.md) ·
[Privacy policy](docs/stage-4/store-listing/privacy-policy.md) · [Terms of service](docs/stage-4/store-listing/terms-of-service.md)

## Environments

StrideSet is offline, so there is no server to stage. The two environments are two builds of the app.
Step-by-step workflow and testing: [Staging and release builds](docs/stage-4/staging-and-release.md).

| | Staging (testing) | Production (release candidate / demo) |
|---|---|---|
| Build type | `debug` | `release` |
| App ID | `ee.ut.cs.mad.strideset.staging` | `ee.ut.cs.mad.strideset` |
| Name under the icon | StrideSet Staging | StrideSet |
| Version name | `1.0-staging` | `1.0.0` |
| Debuggable | yes | no |
| Code shrinking (R8) | off | on (APK ~1.7 MB instead of ~9 MB) |
| Signing | Android debug key | Android debug key (see below) |
| Data | its own database | its own database |

Because the app IDs differ, both can be installed on the same phone at once, and testing never touches the production app's data.

**Staging: build and install**

```bash
./gradlew installDebug          # build and install on a connected phone/emulator
./gradlew assembleDebug         # APK only: app/build/outputs/apk/debug/
./gradlew connectedDebugAndroidTest   # instrumented tests run against staging
```

**Production: build from the latest `main`**

```bash
./gradlew installRelease        # build and install on a connected phone/emulator
./gradlew assembleRelease       # APK only: app/build/outputs/apk/release/app-release.apk
```

StrideSet is not published to an app store, so the release build is signed with Android's debug key only to make the APK installable. Each computer has its own debug key: build demo APKs on one computer, otherwise a phone must uninstall the old APK (and its data) before installing one built elsewhere. A store release would need a dedicated release keystore.
