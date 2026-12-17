# Stage 4 progress (Test & Launch)

Shared team tracker and source for the Stage 4 report. Update it after each merged PR or test session, one line per entry.
Status: ⬜ not started · 🟡 in progress · ✅ done · ❌ fails · ➖ not applicable (say why).
Build and test how-to: [`staging-and-release.md`](staging-and-release.md). Full specs: [`report2.md`](../report2.md) (AC1–AC8 §5, E1–E10 §2, T1–T11 §3).
Detailed manual test results: [`stage-4-qa.md`](stage-4-qa.md).

_Last updated: 2026-12-17 · `v1.0.0` released from `main` at `0e8cc65`_

## Implemented so far

- **Plans:** create, edit and delete plans with per-set reps/weight; custom exercises in the exercise picker.
- **Gym workout:** start from a plan or empty, log/edit sets, add exercises, finish → summary, discard; "Last: 8 × 60 kg" per set from the previous workout (PR #58; weight suggestion descoped); invalid sets can't be completed (PR #55); saved as you go (survives app kill).
- **Run:** GPS tracking with time/distance/pace, pause/resume/finish/discard, foreground service, recovery after the app is killed.
- **Home:** Start workout / Start run; "Resume workout" / "Resume run" while one is in progress (PR #54).
- **Calendar:** month grid with workout/run markers; day list; details popup for each activity (PR #52); error with Retry if activities can't be read (PR #81).
- **Settings:** kg/lb and km/mi; all stored data converts on display.

## Test scenarios (T1–T11)

Full steps in `report2.md` §3. "Last result" = latest manual run: the release candidate `a8d232f` on a Samsung Galaxy A54 (SA) after the Pixel 8 pass (QA).
**AC4 (Stage 4 scope):** the previous result is shown per set; the suggestion and "small increase" rule were descoped (2026-12-14).

| T | Scenario | Pass when | AC | Last result |
|---|---|---|---|---|
| T1 | Create plan "Push day" + custom exercise | Plan listed; custom exercise in picker | AC2, AC3 | ✅ 2026-12-17 (SA01, QA01) |
| T2 | Log 3 sets from "Push day", edit one, finish, restart app | Summary correct; workout in calendar, unchanged after restart | AC1, AC6 | ✅ 2026-12-17 (SA02; the endless finish spinner from QA02 is fixed (PR #73)) |
| T3 | After T2, start "Push day" again | Previous result ("Last: 8 × 60 kg") shown per set; edited value saved | AC4 | ✅ 2026-12-17 (SA03, QA03) |
| T4 | Start, run a few minutes, finish | Time/distance/pace update; summary + calendar entry | AC5 | ✅ 2026-12-17 (SA11, 10+ min with the screen mostly off; QA15. Indoors without GPS signal the distance stays 0 (QA12)) |
| T5 | Calendar: open marked day + activity, then empty day | Right activities, details open; empty-day message | AC6, E1 | ✅ 2026-12-17 (SA08, QA14) |
| T6 | Switch to mi + lb, open past run/workout, restart | Values converted; setting kept | AC7, E10 | ✅ 2026-12-17 (SA04, QA04) |
| T7 | Empty reps, weight "-5", save set | Error shown; set not saved | AC1, E3 | ✅ 2026-12-17 (SA05, QA07) |
| T8 | Start run, deny location | Explanation + open-settings option | AC5, E6 | ✅ 2026-12-17 (SA09, QA16) |
| T9 | Log a set, lock phone / switch apps 1 min, return | Workout still in progress, set kept, timer correct | AC1, E8 | ✅ 2026-12-17 (SA06, QA06) |
| T10 | Open an exercise never logged | No "Last:" line, nothing breaks | AC4, E5 | ✅ 2026-12-17 (SA03, QA03) |
| T11 | Time: open workout, add set, save custom exercise, end run | Local actions ≤ ~500 ms (report2's "network" part ➖: app is offline) | AC8 | ✅ 2026-12-17 (SA16, judged by feel; measured 0.30–0.50 s on the emulator) |

## Stage 3 feedback → status

| F | Feedback point | Status | Where |
|---|---|---|---|
| F1 | No Resume on Home for a backgrounded workout; picking another plan silently reopens the old workout | ✅ fixed | #53, PR #54 |
| F2 | Finished Calendar sessions can't be opened | ✅ fixed | #51, PR #52 |
| F3 | Workout screen shows/saves kg when lb selected | ✅ fixed | #49, PR #50 |
| F4 | Calendar read error shows nothing; only the run's load failure has Retry (report claims more) | 🟡 Calendar fixed (PR #81); run documented as a limitation | Bug log F4a, F4b |
| F5 | CI runs no tests/lint and isn't a required check; only the run flow has a ViewModel | 🟡 CI runs tests + lint; rest open | Activity 12, bug log F5c |
| F6 | No staging APK or release | ✅ release and staging APKs attached to the GitHub Release | [v1.0.0](https://github.com/tugilane/MAD-2026-Group54/releases/tag/v1.0.0) |

## Key activities

| # | Activity | Status | Evidence / next step |
|---|---|---|---|
| 1 | Test all features and user flows | ✅ | T1–T11 passed on a physical Samsung (final pass on the release candidate) and Pixel 8; 129 device tests passed. [QA results](stage-4-qa.md) |
| 2 | Multiple devices, screen sizes, OS versions | 🟡 | Physical Pixel 8 and Samsung Galaxy A54 (SM-A546B), both Android 17, + API 37 emulator; font and display sizes tested (PR #68). Not tested: older Android versions (the app supports Android 8+) |
| 3 | Performance, loading, crashes, network failure, offline | ✅ | Release (R8) 9.0 → 1.65 MB, cold start 0.28 s on the Samsung (SA17), no crash on launch. Airplane Mode passed on the Samsung (SA12); T11 timings measured on the emulator. One-time finish spinner (QA02, PX1) fixed in PR #73. See [QA results](stage-4-qa.md). |
| 4 | Security, permissions, auth, sensitive data | ✅ | Auth ➖ (no accounts). T8 passed on the emulator, Pixel 8 (QA16) and Samsung (SA09). Android Auto Backup stays on (decided 2026-12-15) and is explained in the [privacy policy](store-listing/privacy-policy.md). See [QA results](stage-4-qa.md). |
| 5 | Bug log (severity, repro, owner, status) | ✅ | GitHub issues with repro steps; severity, owner and status in the table below |
| 6 | Fix bugs and polish (layout, feedback, a11y, nav) | ✅ | Units bugs (PR #48, #50), Calendar details (PR #52), Home Resume (PR #54), set validation (PR #55), UI sizing + contrast (PR #68), finish spinner (PR #73), popup buttons + plan weights (PR #79), Calendar error (PR #81). The rest are known limitations of v1.0 |
| 7 | Analytics/crash reporting or privacy-conscious alternative | ✅ | No SDK by design: the app is offline and has no `INTERNET` permission. Crashes and bugs are reported by testers as GitHub issues. Users are told in the [privacy policy](store-listing/privacy-policy.md) |
| 8 | Release-candidate APK/AAB | ✅ | Staging/release builds merged (PR #46): debug-key signed, R8 on. Candidate built from `a8d232f` passed the final Samsung pass without blocking bugs and became v1.0.0 |
| 9 | Draft store listing (description, icon, screenshots, contact) | ✅ | Owner: Oliver. Description, contact, icon (PR #70) and screenshots (PR #71): [`listing.md`](store-listing/listing.md) |
| 10 | Privacy policy + terms matching data practices | ✅ | Owner: Oliver. [Privacy policy](store-listing/privacy-policy.md) and [terms](store-listing/terms-of-service.md), checked against the code; Android backup stays on and is explained |
| 11 | Stable demo release | ✅ | GitHub Release [v1.0.0](https://github.com/tugilane/MAD-2026-Group54/releases/tag/v1.0.0) with `StrideSet-1.0.0.apk`, the exact file tested on the Samsung (same SHA-256) |
| 12 | CI quality gate (F5) | ✅ | `ci.yml` builds the app and runs unit tests and lint on every PR. |

## Bug log

| ID | Bug | Sev | Owner | Status |
|---|---|---|---|---|
| #47 | Weights shown with too many decimals | minor | Patrick | ✅ PR #48 |
| #49 | Workout + summary show/save kg when lb selected (wrong data saved) | major | Patrick | ✅ PR #50 |
| #49b | "kg" label in workout/summary when lb selected | minor | Patrick | ✅ PR #50 |
| #49c | Plan set popup accepted >2 decimals | minor | Patrick | ✅ PR #50 |
| #42 | Invalid workout sets can be completed or finished | major | Kristo | ✅ PR #55 |
| #51 | Calendar: no details popup for a day's workouts/runs; T5 fails (F2) | major | Patrick | ✅ PR #52 |
| F1a / #53 | Home has no "Resume" for an active workout/run | major | Patrick | ✅ PR #54 |
| F1b | Picking a different plan while a workout is active silently reopens the old one (`MainActivity.onStartWorkout`) | major | – | 🟡 mitigated by #53 (Choose workout unreachable from Home while active); code unchanged |
| – | Run start fails silently if GPS not ready | major | – | ✅ not reproducible: a message is shown (code check + SA10, 2026-12-17) |
| #56 | Workouts don't show last performance ("Last:" UI + query existed, not connected) | major | Patrick | ✅ PR #58 |
| F4a / #80 | Calendar: a DB read error crashes the app, no message or Retry (E9) | major | Patrick | ✅ PR #81 |
| F4b | Run: only load failure has Retry; Stage 3 report §8 claims all four | minor | – | Known limitation; correct the claim in the report |
| F5c | Only the run flow has a ViewModel (differs from Stage 2 MVVM plan) | minor | Marten | Known limitation; explain in the report |
| #65 | Calendar: same-day rows not sorted by time | cosmetic | Kristo | ✅ PR #67 |
| #61 | Resume workout → Discard lands on Choose workout, not Home | cosmetic | Kristo | ✅ PR #62 |
| – | `DataStoreSettingsRepositoryTest` fails on Windows (".tmp rename"); passes in CI | minor | – | Known limitation (test only) |
| – | Flaky device tests: `RunFlowTest.backOffersAnExplicitBackgroundExit`, `RunTrackingServiceTest.stoppingTheServiceClosesItsLocationSubscription` | minor | – | Known limitation (test only); both passed in the full run on 2026-12-17 |
| – | Unused `kotlinx-serialization` dependency | cosmetic | – | Known limitation |
| #35a | Workout set row unreadable on small screens/max display size; numbers not centred | major | Oliver | ✅ PR #68 |
| #35b | Plan set popup: labels wrap mid-word and weights are cut off at max font size | major | Oliver | ✅ PR #68 |
| #35c | Calendar at max font size: days 20/30 lose a digit, activity count wraps | minor | Oliver | ✅ PR #68 |
| #35d | Low contrast on unselected tabs, weekday letters and secondary text | minor | Oliver | ✅ PR #68 |
| – | Finishing a workout can occasionally leave an endless loading spinner (also when rotating on the summary) | major | Oliver | ✅ PR #73 |
| – | Buttons in the "leave workout" and "leave run" popups only react on their text, not across the popup width (PX7) | minor | Oliver | ✅ PR #79 |
| – | Repeating a plan starts with the plan's original weights, not the ones used last time (most visible in the premade plans) | major | Oliver | ✅ PR #79 |
| PX2 | Back from the plan editor discards unsaved changes without asking | minor | – | Known limitation |
| PX3 | Plan editor hides each exercise's sets behind Details | cosmetic | – | Known limitation |
| PX4 | Custom exercises can't be renamed or deleted | minor | – | Known limitation |
| PX5 | Sets can be added to an active workout, but not removed | minor | – | Known limitation |
| PX8 | With GPS off, the app can only open Android's location settings, not turn location on | cosmetic | – | Known limitation |
| SX1 | Rotating while the workout's leave popup is open closes the popup; the workout is kept | minor | – | Known limitation |

## Done log

- 2026-12-09 · Staging + release builds, guide `staging-and-release.md`, `RunFlowTest` GPS wait (PR #46)
- 2026-12-09 · Weight display limited to 2 decimals (#47, PR #48)
- 2026-12-10 · Plan popups: 2-decimal limit on typed weights (#49c, PR #50)
- 2026-12-11 · Workout + Workout Complete convert kg/lb and show the right unit (#49, PR #50)
- 2026-12-12 · Calendar rows open a details popup: workout sets in kg/lb, run distance/time/pace (#51, PR #52)
- 2026-12-13 · Home shows "Resume workout"/"Resume run" for an active session; workout "Keep in background" → Home; tracker moved to `docs/` (#53, PR #54)
- 2026-12-14 · Invalid sets can't be completed; finishing needs a valid set (#42, PR #55)
- 2026-12-14 · Workout screen shows "Last: reps × weight" from the previous workout (#56)
- 2026-12-15 · Layouts fixed for small screens and large font/display sizes, text contrast raised (#35, PR #68)
- 2026-12-15 · Full device test run passed on Pixel 8 emulator (Android 17), on the #35 branch (PR #68)
- 2026-12-15 · Finishing a workout always opens the summary; rotating on the summary keeps it open instead of loading forever; regression tests in `FinishWorkoutTest` (PR #73)
- 2026-12-15 · Template launcher icon replaced with the StrideSet icon (PR #70)
- 2026-12-15 · Five store listing screenshots taken on the Pixel 8 emulator with sample data (PR #71)
- 2026-12-15 · Draft store listing written: description, contact and screenshot captions
- 2026-12-15 · Privacy policy and terms of service written; no-analytics decision documented (PR #74)
- 2026-12-15 · CI runs unit tests and lint on every PR, not only the build (F5)
- 2026-12-16 · Plans can be deleted from Edit plan (AC2 complete); finished workouts stay in the Calendar; message when no plans are left (#77)
- 2026-12-16 · Leave popup buttons react across their full width; repeating a plan starts with last time's weights (PR #79)
- 2026-12-17 · Calendar shows an error with Retry when activities can't be read, instead of crashing; tests in `CalendarLoadErrorTest` (#80, PR #81)
- 2026-12-17 · All 129 device tests passed on the Android 17 emulator (#80 branch) and on the Samsung Galaxy A54 (`a8d232f`)
- 2026-12-17 · Final manual pass on the Samsung Galaxy A54, release candidate `a8d232f`: SA01–SA17 passed, one minor bug (SX1)
- 2026-12-17 · Code freeze: no more fixes or features before v1.0; open findings become known limitations (#82)
- 2026-12-17 · StrideSet 1.0.0 released on GitHub (F6)

## Notes for the report

- Decision: app not published → release signed with debug key; store listing is a draft.
- Decision (2026-12-14): progressive-overload weight suggestion (AC4 rule) descoped; only the last result is shown.
- Decision: R8 on for release; device tests only cover staging, so R8 is verified by manual RC testing.
- Finding: unit bugs came from screens using `weightKg` directly instead of `WeightUnit.toLb/toKg`.
- Decision (2026-12-15): secondary text colour is #6F6B66 instead of Figma's #78746F, for WCAG AA contrast on cards.
- Decision (2026-12-16): finishing a workout saves the completed sets' weights to its plan, so the next workout starts with them; target reps stay as planned.
- Decision (2026-12-15): Android Auto Backup stays on (`allowBackup="true"`), so users can restore their history on a new phone.
- Finding: Battery Saver delays GPS on Samsung → flaky run test, fixed by waiting for GPS.
- Feedback F1–F6: list what was fixed; correct Stage 3 claims that didn't match the code (run Retry in §8, see F4b;
  "changing the unit converts all data" is true since PR #50).
