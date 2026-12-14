# Stage 4 QA results

## Airplane Mode test

**Result: 🟡 Partial.** Emulator: `Pixel_8_API_37.1`. Build: StrideSet Staging debug. Airplane Mode: enabled.

- **PASS:** Plans and custom exercises remained available after reopening.
- **PASS:** A workout set was saved and appeared in Calendar after reopening.
- **Observed once:** The finish screen showed a loading spinner for over 10 seconds; a screenshot was captured. After force-stopping and reopening, the workout data was present in Calendar. A later attempt did not reproduce the spinner.
- **PASS:** Settings unit choices changed successfully and were restored.
- **PASS:** The emulator GPS route tracked, and the saved run appeared in Calendar.
