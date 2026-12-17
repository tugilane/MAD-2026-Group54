# Staging and release builds

StrideSet has no server, so "staging" and "production" are two builds of the same app. Both can be installed
on one phone at the same time, each with its own data.

| | Staging | Release candidate (demo) |
|---|---|---|
| Build type | `debug` | `release` |
| Name on the phone | **StrideSet Staging** | **StrideSet** |
| App ID | `ee.ut.cs.mad.strideset.staging` | `ee.ut.cs.mad.strideset` |
| Debuggable | yes | no |
| R8 code shrinking | off | on (~1.7 MB APK instead of ~9 MB) |
| Signed with | your computer's debug key | your computer's debug key (the app is not published) |

**Use staging** to check new work and to debug. **Use the release candidate** for the final test pass and the
demo, because that exact build is what we show.

## Staging: everyday testing and debugging

1. Check out what you want to test (`main` or a PR branch) and pull.
2. Press **▶ Run** (or 🐞 Debug) in Android Studio, or run `./gradlew installDebug`.
3. You can unplug the phone and keep using the app.

Breakpoints, Logcat, Layout Inspector, Database Inspector and the Profiler work as before.
Performance spikes seen in staging may not exist in the release build (debug code is not optimized), so
confirm them on the release build before filing a bug.

## Release candidate: from `main` only

1. `git switch main` and `git pull`. Never build a release from a feature branch.
2. Optional: raise `versionName` / `versionCode` in `app/build.gradle.kts` through a PR (e.g. `1.0.0-rc1`).
3. Build and install on a connected phone: `./gradlew installRelease`
   or build the file only: `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`
   (opening the APK on a phone asks once to allow installs from that source).
4. Tag the commit you built: `git tag v1.0.0-rc1` and `git push origin v1.0.0-rc1`.
5. Test it. Bugs go to the issue tracker and are fixed through normal PRs, then build `rc2`, and so on.
6. A candidate without blocking bugs gets the tag `v1.0.0`: our stable demo release.

Build all demo APKs on **one computer**. Every computer has its own debug key, and a phone can't update an
APK that was signed with a different key without uninstalling it first (which deletes its data).

## Tests

| What | Command |
|---|---|
| Unit tests | `./gradlew testDebugUnitTest` |
| Lint | `./gradlew lintDebug` |
| Both builds compile | `./gradlew assembleDebug assembleRelease` |
| Device tests (phone/emulator connected, screen unlocked) | `./gradlew connectedDebugAndroidTest` |
| One device test class or method | `./gradlew connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=ee.ut.cs.mad.strideset.RunFlowTest"` (add `#methodName` for one test) |

Good to know:
- Device tests run against **staging** and **uninstall it (with its data) when they finish**. Reinstall with
  ▶ Run before testing by hand.
- Device tests never run against the release build, so R8 problems only show up when testing the release
  candidate by hand. A crash that happens only in the release build is most likely R8.
- Turn **Battery Saver off** for device tests and run testing: it delays GPS on some phones.
- On Windows, `DataStoreSettingsRepositoryTest` can fail with "Unable to rename … .tmp". This is a known
  test issue, not a problem with your change.

On Windows use `.\gradlew.bat` instead of `./gradlew`.
