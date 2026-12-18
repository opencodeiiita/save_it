# save_it testing report

- **GitHub username:** yugkartik007
- **Device/emulator:** Android emulator (Pixel-like AVD, arm64-v8a) on macOS
- **Android version:** Android 16 (API 36)

## Features explored and results

| Feature | Result (Pass/Fail) | What I saw |
|---|---|---|
| Build and launch | Pass | App built and launched successfully on the emulator |
| Add expense: ₹120 `Coffee`, Food | Pass | Quick entry parsed amount, title, and category correctly |
| Add expense: ₹250 `yugkartik007` | Pass | Username entered as transaction title and recorded |
| Add income: ₹5,000 | Pass | Income entry worked via quick entry parser |
| Transaction history | Pass | All three transactions visible in the history list |
| Calendar view | Pass | Calendar shows today's date with transactions marked |
| Analytics screen | Pass | Category-wise spending chart displayed correctly |
| Light and dark mode | Pass | Both themes toggle and render properly |
| Delete dialog: Cancel | Pass | Confirmation dialog appears; Cancel aborts deletion |
| Delete dialog: Delete | Pass | Confirmation dialog appears; Delete removes transaction |

## Bugs encountered

None

## Questions

**1. Which feature did you find most useful and why?**

The quick-entry parser is the most useful — typing "120 Coffee #food" instantly creates a categorized expense without navigating multiple screens.

**2. What is one improvement you would suggest?**

Add a recurring expense template feature so regular payments like subscriptions don't need manual re-entry each month.

**3. Did you encounter any unexpected behaviour while using the application?**

No, the app behaved as expected throughout testing.

## Screenshots

| Home | Quick entry | Light mode | Dark mode | Delete dialog |
|---|---|---|---|---|
| ![Home](assets/yugkartik007/home.png) | ![Quick entry](assets/yugkartik007/quick-entry.png) | ![Light](assets/yugkartik007/light-mode.png) | ![Dark](assets/yugkartik007/dark-mode.png) | ![Delete](assets/yugkartik007/delete-dialog.png) |
