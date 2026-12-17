# StrideSet: Stage 4 Report (Test & Launch)

StrideSet 1.0.0 is tested and released: [GitHub Release v1.0.0](https://github.com/tugilane/MAD-2026-Group54/releases/tag/v1.0.0).
This report is a summary. Details are in the [QA results](stage-4-qa.md) and the [progress and bug log](stage-4-progress.md).

| Output | Result |
|---|---|
| QA-tested app | All test scenarios T1–T11 pass on a physical phone |
| Bug reports and fixes | 18 bugs fixed; 12 points left open, none of them blocking |
| Release candidate and demo release | [v1.0.0](https://github.com/tugilane/MAD-2026-Group54/releases/tag/v1.0.0) with a release and a staging APK |
| App-store listing | [Draft listing](store-listing/listing.md) with icon and screenshots |
| Privacy policy and terms | [Privacy policy](store-listing/privacy-policy.md), [terms of service](store-listing/terms-of-service.md) |

## 1. Testing

| Device | Android | What we tested |
|---|---|---|
| Samsung Galaxy A54 (physical) | 17 | Final release build: 17 manual tests. Staging build: all 129 automated device tests |
| Google Pixel 8 (physical) | 17 | Earlier release build: 17 manual tests, font and display sizes |
| Pixel 8 (emulator) | 17 | Staging build: permissions, response times, airplane mode |

- **Features and flows:** plans, workouts, runs, calendar and settings were tested by hand, including an outdoor run with the screen off.
- **Screen sizes:** smallest to largest font and display size. The layout problems we found were fixed.
- **Automated:** 46 unit tests and 129 device tests. GitHub Actions builds the app and runs the unit tests and lint on every pull request.
- **Not tested:** Android versions older than 17, although the app supports Android 8 and newer.

## 2. Performance and offline use

- **Start-up:** about 0.28 s on the Samsung (median of 5 cold starts).
- **Actions** such as adding a set or saving a run: about 0.3–0.5 s, measured by hand on the emulator.
- **App size:** about 1.7 MB, down from 9 MB, after turning on code shrinking (R8).
- **Crashes:** none in the final manual pass. Testing did show that a failed database read would crash the Calendar. It now shows an error with Retry.
- **Network failure:** does not apply, because the app never uses the network. Everything works in airplane mode.
- **Interruptions:** unfinished workouts and runs are restored after the app is closed.

## 3. Security, privacy and analytics

- **No accounts and no internet permission**, so the app itself cannot send data anywhere. There is no login to test.
- **Location** is requested only when a run starts. If it is denied, the app explains why it is needed and links to settings.
- **Stored data** stays on the phone. For runs, only distance and time are saved, not the route.
- **Android backup** stays on, so users can restore their history on a new phone. The privacy policy explains this.
- **Analytics and crash reporting:** none, as a privacy-conscious choice. They would need internet access and send data off the phone. Instead, we used
  Android's crash log during testing and recorded problems in the bug log.

## 4. Bugs and polish

The [bug log](stage-4-progress.md#bug-log) lists each bug's severity, owner and status. The larger ones also have a GitHub issue with a description or steps to reproduce.
The most important fixes:

| Bug | Severity | Fix |
|---|---|---|
| Weights saved in the wrong unit when pounds were selected | major | PR #50 |
| Calendar activities could not be opened | major | PR #52 |
| No way to resume an unfinished workout or run from Home | major | PR #54 |
| Invalid sets could be completed | major | PR #55 |
| Workout screen unreadable at the largest display size | major | PR #68 |
| Endless loading after finishing a workout | major | PR #73 |
| Calendar crashed if activities could not be read | major | PR #81 |

**Polish:** stronger text contrast, larger tap areas in popups, "Last: 8 × 60 kg" next to each set, and the option to delete plans.

**Main known limitations:**
- Leaving the plan editor discards unsaved changes without asking.
- Custom exercises cannot be renamed or deleted, and sets cannot be removed from an active workout.
- Rotating the phone closes the workout's "Leave this workout?" popup. The workout is kept.

**Scope change:** the app shows the last result for each set, but does not suggest a new weight. We cut the suggestion to reduce the Stage 4 scope.

## 5. Feedback from Stage 3

| Feedback | Result |
|---|---|
| No Resume on Home | Fixed (PR #54) |
| Finished sessions cannot be opened from the Calendar | Fixed (PR #52) |
| Workout uses kg when lb is selected | Fixed (PR #50) |
| Missing error messages with Retry | Calendar fixed (PR #81). On the run screen, only a failed load has Retry. Our Stage 3 report wrongly claimed more |
| No tests in CI; only the run screen has a ViewModel | Tests and lint added (PR #76). The other screens still work without a ViewModel |
| No staging APK or release | Both APKs are in the GitHub Release |

## 6. Release and demo

- The release APK attached to v1.0.0 is the exact file that passed the final Samsung test. Installation steps are in the [README](../../README.md#install-on-a-phone).
- The app is not published in a store, so the listing is a draft and the APK is signed with a debug key.
- The poster for the final session was made in Figma (#57).

## AI use disclaimer

All team members used AI tools during this stage, for example to write and review code, write tests and draft documentation.

- Every code change reached `main` through a pull request approved by another team member. AI never approved or merged anything.
- Whoever opened a pull request was responsible for understanding and testing its content, including AI-written parts.
- Hands-on testing on physical phones was done by team members. AI tools helped run the automated tests and write down the results.

This report was drafted with AI assistance from the repository's code and documentation, then checked and edited by the team.
The team is responsible for all final content.
