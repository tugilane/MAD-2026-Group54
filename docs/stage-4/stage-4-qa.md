# Stage 4 QA results

Manual test results. Summary per test scenario and the bug log: [`stage-4-progress.md`](stage-4-progress.md).
Status: ⬜ not tested · 🟡 partial · ✅ pass · ❌ fail.

| Device | Android | Build | Date | Status |
|---|---|---|---|---|
| [Samsung Galaxy A54 5G](#samsung-galaxy-a54-5g--final-release-test) (physical) | 17 | release `a8d232f` | 2026-12-17 | ✅ all 17 tests passed, 1 minor bug |
| [Pixel 8](#pixel-8--physical-tests) (physical, GrapheneOS) | 17 | release `c5b6e50` | 2026-12-14 | ✅ tested, findings below |
| [Pixel 8](#emulator-tests) (emulator) | 17 (API 37.1) | staging debug | 2026-12-14 to 15 | ✅ tested, findings below |

## Samsung Galaxy A54 5G — Final release test

Final pass on the release candidate. Samsung A54 . App: release `1.0`
Installed as an update over an older release build. Date: 2026-12-17.

| ID | Test flow | Steps and expected result | Result |
|---|---|---|---|
| SA01 | Plans (T1, #77) | Create "Push day" with Bench press 3 × 8 and a custom exercise, save, reopen. Details remain; the custom exercise is in the picker. Delete another plan; it disappears and its finished workouts stay in Calendar. | **✅ Pass.** |
| SA02 | Workout and saving (T2, PX1) | Start "Push day", complete 3 sets, edit one, finish. The summary opens without an endless spinner. Reopen the app; summary values match Calendar. | **✅ Pass.** |
| SA03 | Previous results (T3, T10, PR #79) | Start "Push day" again. Each set shows "Last: …" and starts with last time's weight. An exercise never logged shows no "Last:" line. | **✅ Pass.** |
| SA04 | Units (T6) | Switch to lb and miles, open a past workout and run, reopen the app. Values convert; the setting is kept. | **✅ Pass.** |
| SA05 | Invalid input (T7) | Complete a set with empty reps, then with weight -5. An error shows and the set is not completed. Correct it; completion works. | **✅ Pass.** |
| SA06 | Workout interruption (T9, PX7) | Log a set, lock the phone for a minute, return. Sets and timer remain. In the leave popup, tap the edge of a button, not its text; it reacts. | **✅ Pass.** |
| SA07 | App killed (E8) | Swipe the app away during a workout, then during a run. Home shows Resume and the saved progress is there. | **✅ Pass.** |
| SA08 | Calendar (T5, #65) | Open a day with a workout and a run: rows are in time order and open the right details. An empty day shows "No activities on this day". Change months. | **✅ Pass.** |
| SA09 | Location denied (T8) | Deny location and start a run. An explanation with Open settings appears. Allow it; the run starts. | **✅ Pass.** |
| SA10 | GPS off (PX8) | Turn location off and start a run. A message appears. Turn location on; the run starts. | **✅ Pass.** |
| SA11 | Outdoor run, screen off (T4) | Run or walk 10+ minutes, mostly with the screen off. Pause, resume, finish. Distance keeps growing; summary matches Calendar. | **✅ Pass.** |
| SA12 | Airplane mode | Turn it on. Plans, a workout, Calendar and Settings all work. | **✅ Pass.** |
| SA13 | Rotation | Rotate on every screen and with a popup open. Nothing typed or selected is lost. | **✅ Pass, one minor bug.** Rotating while the workout's leave popup is open closes the popup (SX1). Everything else kept its state. |
| SA14 | Large text (PR #68) | Maximum font size, then maximum display size. Workout, set popup and Calendar stay readable and reachable. | **✅ Pass.** |
| SA15 | TalkBack | Calendar days read the full date; buttons have labels. | **✅ Pass.** |
| SA16 | Response times (T11) | Open workout, add a set, save a custom exercise, finish a run. Each feels like about 0.5 s or less. | **✅ Pass.** |
| SA17 | Cold start | Start the app after a force-stop, 5 times (`adb shell am start -W`). | **✅ Pass.** 266–304 ms, median 276 ms. No crash logged. |

**Automated device tests: ✅ 129 of 129 passed** in 2 min 10 s (staging build of `a8d232f`, 2026-12-17). They include `CalendarLoadErrorTest`,
because the Calendar's load error with Retry (#80) can't be triggered by hand.

### Samsung — Findings

| ID | Finding | Result / follow-up | State |
|---|---|---|---|
| SX1 | Rotating the phone while the workout's leave popup (Back: keep in background, finish, discard) is open closes the popup (SA13). | **Minor bug.** The workout is kept; press Back again to reopen the popup. Cause: `WorkoutScreen` keeps its popups in `remember`, which is lost on rotation; the run screen uses `rememberSaveable`. | Known limitation |

## Pixel 8 — Physical tests

GrapheneOS Android 17, build `2026113001`. App: release, commit `c5b6e50`. Date: 2026-12-14.

| ID | Test flow | Steps and expected result | Result |
|---|---|---|---|
| QA01 | Plan creation (T1) | Create a plan with exercises, sets, reps, weights, and a custom exercise. Save and reopen. All details remain; the custom exercise appears in the picker. | **✅ Pass.** Flow worked as expected; usability findings below still apply. |
| QA02 | Workout and saving (T2) | Start from the plan, complete three sets, edit one, and finish. Reopen the app. Summary and Calendar show the saved values. | **✅ Pass, but with potential bug.** First try a white loading screen remained for 8 minutes after finishing workout; I exited with system Back. Other attempts won't recreate this invalid state. Otherwise logging/editing and persistence worked. |
| QA03 | Previous results (T3, T10) | Start another workout with an exercise completed before. Its last results appear. An exercise never completed shows no invented result and works normally. | **✅ Pass.** Both previous-history and no-history flows worked. |
| QA04 | Units (T6) | Switch to lb/miles and reopen saved activities. Values convert and settings survive reopening. Save 100 lb, then view in kg: approximately 45.36 kg. | **✅ Pass.** The units flow worked as expected. |
| QA05 | Run recovery | Force-stop during an unfinished run, then reopen. The saved run is recoverable paused and can resume. Tracking is not expected while force-stopped. | **✅ Pass.** Run recovered paused after force-stop and was resumable. |
| QA06 | Workout interruption (T9) | Log a set, lock the phone/switch apps for a minute, then resume from Home. Sets and timer remain. Discard and confirm; Home appears and Resume disappears. | **✅ Pass.** Workout interruption, Resume, and Discard flow worked as expected. Earlier QA11 remains a separate reported issue. |
| QA07 | Invalid workout input (T7) | Try completing a set with empty reps or negative weight. Invalid values receive feedback and cannot be completed. Correct them; completion works. | **✅ Pass.** Invalid workout input flow worked as expected. |
| QA08 | Plan rows and reordering | Add the same exercise twice with different sets. Reorder, replace one exercise, and remove one row. Save/reopen; rows and their set details remain correct. | **✅ Pass.** Plan rows and reordering flow worked as expected. |
| QA09 | Rotation and Cancel | Edit an open set popup and rotate. Done keeps edits. Repeat with Cancel; previously confirmed values remain. | **✅ Pass.** Rotation and Cancel flow worked as expected. |
| QA10 | Layout and keyboard | Use long lists, open the keyboard, rotate, and increase system text size. Inputs, units, buttons, and calendar stay readable and reachable. | **✅ Pass after fixes (PR #68).** Before the fix: Tested font size at maximum, medium, and minimum, and display size at maximum, medium, and minimum. Larger sizes exposed layout issues in active workouts, exercise details, and Calendar; see screenshots below. Number-input alignment is also visible in the existing images (PX6). |
| QA11 | Leave active workout | Open the leave-active-workout dialog and try Discard or Finish and save. The selected action should work. | **✅ Pass.** The buttons work, but the button length depends on the label length (PX7). |
| QA12 | Indoor GPS observation | Start a run indoors and observe signal messages, time, distance, and pace. | **❌ Fail.** Inside apartment building, “Searching for GPS” changed to “GPS signal lost — time is still tracking.” Timer continued; distance stayed 0.00 km and average pace was “-”. No GPS fix or recovery was observed. Run appeared in Calendar at 0.00 km (QA12). |
| QA13 | Background run | Background an active run and return. Also check screen locking and returning through the notification. | **✅ Pass.** Confirmed on an outdoor walk. |
| QA14 | Calendar (T5) | Open workout/run details on marked dates, then an empty day. Details match saved sessions; empty-day message appears. | **✅ Pass.** Calendar worked and displayed the indoor run at 0.00 km and outdoor run of 0.5km |
| QA15 | Outdoor run (T4) | Walk/run outdoors for several minutes. Time, distance, and pace update. Pause, wait, resume, finish, and compare the summary with Calendar. | **✅ Pass.** Outdoor walk registered with 0.5km, avg pace 27:57 and time 13:51. |
| QA16 | Location permission (T8) | Deny location, attempt a run, then grant access through Settings and retry. A clear explanation appears, and retry starts tracking. | **✅ Pass.** Denied location before run and was given warning in app, allowed through settings and completed run successfully |
| QA17 | GPS disabled | Turn location off and attempt a run. Enable location and retry; tracking starts. | **✅ Pass, but with potential bug.** Turned location off. Confirming the app's prompt to turn it on did not turn it on; it had to be turned on manually (PX8). Otherwise worked. |


### Pixel 8 — Bugs and usability improvements

States updated 2026-12-17. "Known limitation" = not fixed in v1.0.

| ID | Finding | Result / follow-up | State |
|---|---|---|---|
| PX1 | One time event of finishing a workout leaves a white screen with a central loading indicator for 8 minutes (QA02). | **One-time app-state fail.** I exited with system Back after waiting 8 minutes. Workout was saved in Calendar and remained after reopening. Similar to the emulator spinner observation below. | ✅ Fixed (PR #73) |
| PX2 | Back from creating or editing a workout plan, discarded the unsaved draft without confirmation, causing accidental loss of work. | **Usability fix proposed.** Ask for confirmation before discarding a changed plan draft. | Known limitation |
| PX3 | Sets, reps, and weights are hidden behind each exercise's Details action. | **Usability concern.** When creating or editing exercise plans, it would be easier to read exercise details if they weren't all hidden. Each exercise's sets, reps and weights open separately by tapping that exercise. | Known limitation |
| PX4 | Custom exercises can be created, but there is no way to rename or delete the saved library entries. | **Usability concern.** I could change custom exercise name during initial plan creation (because they are saved only after a plan is saved), but could not later manage the saved exercise. They could pile up. | Known limitation |
| PX5 | Workout sets can be added during an active workout, but can't be removed. | **Usability concern.** You can add unlimited amount of new sets during an active workout, but can't remove them. They might clog up the screen. | Known limitation |
| PX6 | Numbers sit near the top of input fields instead of being vertically centered. | **Usability concern.** Visible in the existing screenshots; a separate alignment screenshot is unnecessary. | ✅ Fixed (PR #68) |
| PX7 | Leave-active-workout dialog buttons have different widths depending on label length (QA11). | **Usability concern.** Buttons should either have an outline or be full width. | ✅ Fixed (PR #79) |
| PX8 | Confirming the app's prompt to enable location did not turn location on (QA17). | **Potential bug.** Location had to be enabled manually; the run worked afterward. The app's button only opens Android's location settings, because an app can't turn location on itself. | Known limitation |

### Pixel 8 — Layout screenshots

Taken before the fixes in PR #68. Only the maximum font and display sizes broke the layout. All screenshots: [`screenshots-14-12-2026/pixel8`](screenshots-14-12-2026/pixel8).

| Setting | Screen | Observed issue | State |
|---|---|---|---|
| Maximum display size | [Active workout](screenshots-14-12-2026/pixel8/display-size-max-2.jpg) | Set rows unreadable | ✅ Fixed |
| Maximum font size | [Edit exercise details](screenshots-14-12-2026/pixel8/font-size-max-1.jpg) | Bad text wrapping | ✅ Fixed |
| Maximum font size | [Calendar](screenshots-14-12-2026/pixel8/font-size-max-3.jpg) | Only problem on screen is the "7 activities" label | ✅ Fixed |

## Emulator tests

### T8 — Denied location permission

**Result: ✅ Pass.** Emulator: Pixel 8 API 37.1 (Android 17). Build: StrideSet Staging debug.

- **PASS:** Denied location permission when starting a run; the app explained that precise location is needed and displayed an **Open settings** button.

### T11 — Local action timing

**Result: ✅ Pass (approximate manual measurements).** Emulator: Pixel 8 API 37.1 (Android 17). Build: StrideSet Staging debug. Times were measured approximately.

| Action | Approximate time |
|---|---:|
| Open workout | 0.50 s |
| Add a set | 0.30 s |
| Apply a custom exercise | 0.35 s |
| Save a run | 0.50 s |

### Additional screen response timings

Approximate manual measurements; these are observations, not formal pass/fail criteria.

| Action | Approximate time |
|---|---:|
| Open Calendar | 0.30 s |
| Open a workout from Calendar | 0.50 s |
| Open Settings | 0.40 s |
| Change a unit | 0.20 s |
| Finish a workout | 0.30 s |

### Airplane Mode test

**Result: 🟡 Partial.** Emulator: `Pixel_8_API_37.1` (Android 17). Build: StrideSet Staging debug. Airplane Mode: enabled.

- **✅ Pass:** Plans and custom exercises remained available after reopening.
- **✅ Pass:** A workout set was saved and appeared in Calendar after reopening.
- **🟡 Observed once:** The finish screen showed a loading spinner for over 10 seconds; a screenshot was captured. After force-stopping and reopening, the workout data was present in Calendar. A later attempt did not reproduce the spinner. Fixed in PR #73.
- **✅ Pass:** Settings unit choices changed successfully and were restored.
- **✅ Pass:** The emulator GPS route tracked, and the saved run appeared in Calendar.

## Privacy, permissions and data

- **Permissions:** location is asked only when a run starts; denying it is handled (T8, QA16). No internet permission.
- **Android backup:** stays on (`allowBackup="true"`), decided 2026-12-15; explained in the privacy policy.
- **Documents:** [`privacy-policy.md`](store-listing/privacy-policy.md) and [`terms-of-service.md`](store-listing/terms-of-service.md), checked against the code (PR #74).
