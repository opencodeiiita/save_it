# save_it Testing Report

GitHub username: NotAditya01  
Device: Samsung Galaxy M12 (SM-M127G), Android 13 (physical phone over USB debugging)  
APK tested: `app/build/outputs/apk/debug/app-debug.apk` built from main (`51d2f15`) via `./gradlew assembleDebug`

## What i tested

- First time onboarding (`Welcome to Save.it`): picked INR currency and made a `Primary` account, skipped spending limits
- Home screen (`Save.it`) with account filter chips (`All`, `Primary`, `+ New`) and period tabs (`Today`, `Month`, `Year`)
- Quick entry bar (`Amount Name #Category`) at the bottom:
  - `120 Coffee #food` (`-120 INR`)
  - `250 NotAditya01 #other` (`-250 INR`)
  - `5000 Salary #income` (`+5000 INR`)
- Swiping left on a transaction to delete it
- Settings page: currency chips, Light / Dark / System Default theme, accent color options

## Results

| What I checked | Status | Notes |
|---|---|---|
| Install and open `save_it` (`com.phi.nance`) on Android 13 | Pass | Installed via `adb install -r` and opened fine |
| Onboarding with INR + `Primary` | Pass | Worked smoothly |
| Add `120 Coffee #food` | Pass | Showed up under Today with Food icon and `-120 INR` |
| Add `250 NotAditya01 #other` | Pass | Showed up under Today with `-250 INR` |
| Add `5000 Salary #income` | Pass | Showed up under Today with `+5000 INR` |
| `Today` / `Month` / `Year` and `All` / `Primary` filters | Pass | Switched fine |
| Light and Dark theme in Settings | Pass | Theme changes right away, small status bar issue in light mode |
| Transaction history & calendar screen | Fail | Couldn't reach it because bottom nav bar is commented out in `NavGraph.kt` |
| Analytics screen | Fail | Same reason, no button on home screen to open Analytics in this build |
| Delete confirmtion dialog (Cancel and Delete) | Fail | Swiping left in this APK deleted the item straight away without asking |

## Bugs I found

1. Swipe to delete skips the confirmtion popup in the release APK. When i swiped left on a row it got deleted immediately without any Cancel/Delete dialog.
2. The summary card on Home ignores income in the total. Even with `+5000 INR` Salary and `-370 INR` spent today, it still showed `370 INR` on top without saying "spent" or showing net balance.
3. No way to open Calendar/Transactions or Analytics screens from Home becuase the bottom bar is disabled in `NavGraph.kt`.
4. In Light mode on Settings, the top status bar icons (time, battery) stay white on a white background so they are hard to see.

## Screenshots

- Home screen with `Salary`, `NotAditya01`, and `Coffee`: `testing-reports/assets/home_txs.png`
- Settings in Light mode: `testing-reports/assets/settings_light.png`
- Settings in Dark mode: `testing-reports/assets/settings_dark.png`

## Screen recording

- 31 sec continuous recording on Galaxy M12: `testing-reports/assets/save_it_demo.mp4` (shows typing `Lunch 180 #food`, switching filters, and opening Settings)

## Questions

1. **Which feature did you find most useful and why?**  
   The quick entry input at the bottom is easily the nicest part. Being able to type `120 Coffee #food` in one line saves a lot of taps compared to filling seperate forms every time.

2. **What is one improvement you would suggest?**  
   Turn the bottom nav bar back on so users can actually get to Analytics and Calendar, and make sure swipe to delete shows a confirmtion dialog first so you dont delete entries by mistake.

3. **Did you encounter any unexpected behaviour while using the application?**  
   Yeah, swiping left deleted a transaction right away with no popup, the top summary card showed `370 INR` even after adding `+5000 INR` income, and Light mode left white status bar text on a white header.
