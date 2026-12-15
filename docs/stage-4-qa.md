# Stage 4 QA results

## Pixel 8 — Physical tests

GrapheneOS Android 17, build `2026113001`. App: release, commit `c5b6e50`. Date: 14.12.2026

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
| QA10 | Layout and keyboard | Use long lists, open the keyboard, rotate, and increase system text size. Inputs, units, buttons, and calendar stay readable and reachable. | **✅ Pass. fixes been applied.** Before fix: Tested font size at maximum, medium, and minimum, and display size at maximum, medium, and minimum. Larger sizes exposed layout issues in active workouts, exercise details, and Calendar; see screenshots below. Number-input alignment is also visible in the existing images (PX6). |
| QA11 | Leave active workout | Open the leave-active-workout dialog and try Discard or Finish and save. The selected action should work. | **✅ Pass.** The buttons work, but the lenght of button depends on the button label lenght. |
| QA12 | Indoor GPS observation | Start a run indoors and observe signal messages, time, distance, and pace. | **❌ Fail.** Inside apartment building, “Searching for GPS” changed to “GPS signal lost — time is still tracking.” Timer continued; distance stayed 0.00 km and average pace was “-”. No GPS fix or recovery was observed. Run appeared in Calendar at 0.00 km (QA12). |
| QA13 | Background run | Background an active run and return. Also check screen locking and returning through the notification. | **✅ Pass.** Outdoor walk confirms |
| QA14 | Calendar (T5) | Open workout/run details on marked dates, then an empty day. Details match saved sessions; empty-day message appears. | **✅ Pass.** Calendar worked and displayed the indoor run at 0.00 km and outdoor run of 0.5km |
| QA15 | Outdoor run (T4) | Walk/run outdoors for several minutes. Time, distance, and pace update. Pause, wait, resume, finish, and compare the summary with Calendar. | **✅ Pass.** Outdoor walk registered with 0.5km, avg pace 27:57 and time 13:51. |
| QA16 | Location permission (T8) | Deny location, attempt a run, then grant access through Settings and retry. A clear explanation appears, and retry starts tracking. | **✅ Pass.** Denied location before run and was given warning in app, allowed through settings and completed run successfully |
| QA17 | GPS disabled | Turn location off and attempt a run. Enable location and retry; tracking starts. | **✅ Pass, but with potential bug** Turned off location. when confirming and applying prompt to turn on location again by app, location was not turned on. Had to manually turn it on. Otherwise worked.  |


### Pixel 8 — Bugs and usability improvements - 14.12.2026 - build commit `c5b6e50`

| ID | Finding | Result / follow-up | State |
|---|---|---|---|
| PX1 | One time event of finishing a workout leaves a white screen with a central loading indicator for 8 minutes (QA02). | **One-time app-state fail.** I exited with system Back after waiting 8 minutes. Workout was saved in Calendar and remained after reopening. Maybe similar to the emulator spinner observation below. | ⬜ |
| PX2 | Back from creating or editing a workout plan, discarded the unsaved draft without confirmation, causing accidental loss of work. | **Usability fix proposed.** Ask for confirmation before discarding a changed plan draft. | ⬜ |
| PX3 | Sets, reps, and weights are hidden behind each exercise's Details action. | **Usability concern.** When creating or editing exercise plans, it would be easier to read exercise details if they werent all hidden. Sets, reps and weights of each exercise are accessed each separetly by pressing on the chosen exercise. | ⬜ |
| PX4 | Custom exercises can be created, but there is no way to rename or delete the saved library entries. | **Usability concern** I could change custom exercise name during initial plan creation (because they are saved only after a plan is saved), but could not later manage the saved exercise. They could pile up. | ⬜ |
| PX5 | Workout sets can be added during an active workout, but can't be removed. | **Usability concern.** You can add unlimited amount of new sets during an active workout, but can't remove them. They might clog up the screen. | ⬜ |
| PX6 | Numbers sit near the top of input fields instead of being vertically centered. | **Usability concern.** Visible in the existing screenshots; a separate alignment screenshot is unnecessary. | ⬜ |
| PX7 | Leave-active-workout dialog buttons have different widths depending on label length (QA11). | **Usability concern.** buttosn should have either outline or be full lenght each. | ⬜ |
| PX8 | Confirming the app's prompt to enable location did not turn location on (QA17). | **Potential bug.** Location had to be enabled manually; the run worked afterward. | ⬜ |

### Pixel 8 — Layout screenshots - 14.12.2026 - build commit `c5b6e50`

Larger font and display sizes exposed layout problems as expected. Multiple screenshots were made, only maximum sizes broke the application.

| Setting | Screen | Observed issue | State |
|---|---|---|---|
| Maximum display size | [Active workout](screenshots/pixel8/display-size-max-2.jpg) | Insanely broken | ✅ Fixed |
| Maximum font size | [Edit exercise details](screenshots/pixel8/font-size-max-1.jpg) | Bad text wrapping | ✅ Fixed |
| Maximum font size | [Calendar](screenshots/pixel8/font-size-max-3.jpg) | Only problem on screen is the "7 activities" label | ✅ Fixed |

## T8 — Denied location permission

**Result: ✅ Pass.** Emulator: Pixel 8 API 37.1 (Android 17). Build: StrideSet Staging debug.

- **PASS:** Denied location permission when starting a run; the app explained that precise location is needed and displayed an **Open settings** button.

## T11 — Local action timing

**Result: ✅ Pass (approximate manual measurements).** Emulator: Pixel 8 API 37.1 (Android 17). Build: StrideSet Staging debug. Times were measured approximately.

| Action | Approximate time |
|---|---:|
| Open workout | 0.50 s |
| Add a set | 0.30 s |
| Apply a custom exercise | 0.35 s |
| Save a run | 0.50 s |

## Additional screen response timings

Approximate manual measurements; these are observations, not formal pass/fail criteria.

| Action | Approximate time |
|---|---:|
| Open Calendar | 0.30 s |
| Open a workout from Calendar | 0.50 s |
| Open Settings | 0.40 s |
| Change a unit | 0.20 s |
| Finish a workout | 0.30 s |

## Airplane Mode test

**Result: 🟡 Partial.** Emulator: `Pixel_8_API_37.1` (Android 17). Build: StrideSet Staging debug. Airplane Mode: enabled.

- **✅ Pass:** Plans and custom exercises remained available after reopening.
- **✅ Pass:** A workout set was saved and appeared in Calendar after reopening.
- **🟡 Observed once:** The finish screen showed a loading spinner for over 10 seconds; a screenshot was captured. After force-stopping and reopening, the workout data was present in Calendar. A later attempt did not reproduce the spinner.
- **✅ Pass:** Settings unit choices changed successfully and were restored.
- **✅ Pass:** The emulator GPS route tracked, and the saved run appeared in Calendar.

## Reusable test-entry template

Copy and fill in this format for each manual test:

## [Test ID] — [Test name]

**Result: [status].** Emulator: [device and API]. Build: [build]. Network: [mode, if relevant].

- **PASS:** [what worked]
- **FAIL/Observation:** [what failed or was unusual]
- **Evidence:** [screenshot, recording, or none]
- **Retest:** [result or not retested]

For timing checks, use a small table:

| Action | Approximate time |
|---|---:|
| [Action] | [time] |

## Security and data-handling check

Copy this for each security or privacy-related check:

### [Check name]

**Result: [status].** Device: [device and Android version]. Build: [build].

- **Data or permission checked:** [what was checked]
- **Steps:** [what you did]
- **Expected result:** [what should happen]
- **Actual result:** [what happened]
- **Evidence:** [screenshot, recording, or none]
- **Related issue and retest:** [issue link and result, or none]

## Privacy policy and terms status

These are separate user-facing documents; record their status and links here.

- **Android backup decision:** keep it on (`allowBackup="true"`), decided 2026-12-15; explained in the privacy policy
- **Privacy policy:** draft — [`privacy-policy.md`](store-listing/privacy-policy.md)
- **Terms of service:** draft — [`terms-of-service.md`](store-listing/terms-of-service.md)
