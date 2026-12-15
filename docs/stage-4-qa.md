# Stage 4 QA results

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

- **PASS:** Plans and custom exercises remained available after reopening.
- **PASS:** A workout set was saved and appeared in Calendar after reopening.
- **Observed once:** The finish screen showed a loading spinner for over 10 seconds; a screenshot was captured. After force-stopping and reopening, workout data was present in Calendar. A later attempt did not reproduce the spinner.
- **PASS:** Settings unit choices changed successfully and were restored.
- **PASS:** The emulator GPS route tracked, and the saved run appeared in Calendar.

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
