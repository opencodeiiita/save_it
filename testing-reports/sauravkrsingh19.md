# save_it testing report

- **GitHub username:** sauravkrsingh19
- **Device/emulator:** Physical Android smartphone (sideloaded debug APK)
- **Android version:** Android 15

## Features explored and results

| Feature | Result (Pass/Fail) | What I saw |
|---|---|---|
| Build and launch | Pass | App installed and opened normally after allowing install from unknown sources |
| Add expense: ₹120 `Coffee`, Food | Pass | Transaction saved with correct amount, title and category |
| Add expense: ₹250 `sauravkrsingh19` | Pass | Saved and visible in history with my GitHub username as title |
| Add income: ₹5,000 | Pass | Income recorded and reflected in totals |
| Transaction history | Pass | All created transactions listed correctly |
| Calendar view | Not accessible | The Calendar tab exists inside the Transactions screen, but the bottom navigation bar is commented out in `NavGraph.kt`, so that screen can't be reached in the current build |
| Light and dark mode | Pass | Both themes work, dark mode looks clean |
| Delete dialog: Cancel | Pass | Dialog dismissed, transaction kept |
| Delete dialog: Delete | Pass | Transaction removed after confirming |

## Bugs encountered

- Bottom navigation bar is commented out in `NavGraph.kt`, making the Transactions (Log), Analytics (Stats), Friends, and Settings-adjacent screens unreachable from the UI. Home screen works as the main screen, but several implemented screens are dead code.

## Questions

**1. Which feature did you find most useful and why?**

Quick expense entry — it only takes a few taps to add a transaction, so logging spending doesn't feel like a chore.

**2. What is one improvement you would suggest?**

Add a search bar to find old entries quickly when the transaction list gets long.

**3. Did you encounter any unexpected behaviour while using the application?**

Yes — I could not find any way to reach the Calendar, Analytics or Friends screens. Checking the source, the bottom navigation bar in NavGraph.kt is commented out and no other navigation path exists, so those screens appear unreachable in this build.

## Screenshots

Screen recording attached to the PR description.
