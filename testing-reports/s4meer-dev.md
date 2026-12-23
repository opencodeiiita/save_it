# Testing Report — s4meer-dev

- **Tester:** `@s4meer-dev`
- **Device:** OPPO CPH2527 (physical device via USB)
- **OS Version:** Android 15 (API 35)
- **App Version:** Save.it v1.0 (`com.phi.nance`, debug build from `c6d9664`)
- **Currency / Account:** INR (`Cash`)

---

## What I Tested

- Built the debug APK locally (`./gradlew assembleDebug`) and installed it on a physical Android 15 phone.
- Walked through onboarding (set currency to `INR`, created the default `Cash` account, and checked spending limits).
- Added expense `Coffee` (`₹120`, category `Food`) using the quick-entry bar (`Coffee 120 #food`).
- Added expense `s4meer-dev` (`₹250`, category `Other`) using the `+` detailed form.
- Added income `Salary` (`₹5,000`, category `Other`) using the `+` detailed form.
- Checked live updates on the Home summary card (Spent, Income, Net, Balance) and 7-day bar chart.
- Opened **History** (`List` and `Calendar` tabs, toggled `Filters`).
- Tested swipe-to-delete confirmation on `Coffee`: tapped **Cancel** first (entry stayed), then swiped again and tapped **Delete** (totals updated cleanly).
- Checked **Stats** (Analytics) and **Friends** screens.
- Switched between **Dark** and **Light** themes from **Settings**.

---

## Test Results

| Area | What was checked | Result | Notes |
| --- | --- | --- | --- |
| Onboarding | Currency selection, initial account, limits | Pass (with minor UI note) | Limits appear as Daily -> Yearly -> Monthly instead of Daily -> Monthly -> Yearly |
| Quick Entry | Typing `Coffee 120 #food` and saving | Pass | Parsed title, amount, and `#food` tag accurately |
| Detailed Add Form | Expense (`s4meer-dev`, ₹250) and Income (`Salary`, ₹5,000) | Pass | Updated Home totals and balance right away |
| History & Calendar | List view, filter toggle, Calendar view | Pass | Dec 24 showed the dot indicator and entries matched |
| Delete Confirmation | Swipe left -> Cancel, then swipe left -> Delete | Pass | Cancel kept `Coffee`; Delete removed it and updated totals to ₹250 spent / +₹4,750 net |
| Analytics (`Stats`) | Averages, Income vs Expenses bar, Expense Distribution | Partial | Calculations are right, but Dark Mode label contrast and x-axis overlap need fixes |
| Friends | Opening Friends from Home | Pass | Screen loads without issues (placeholder / social view) |
| Theme Switching | Dark -> Light -> Dark in Settings | Pass | Applied immediately across Home and Settings |

---

## Bugs & UI Issues Observed

1. **Dark text on dark background in Analytics (Dark Mode):** On the `Stats` screen in Dark Mode, labels such as `Income`, `Expense`, and `(100%) Other` render in very dark text against the dark card background, making them hard to read.
2. **Chart x-axis labels overlap the Income bar:** Inside `Income vs Expenses`, the axis values (`0.0`, `1250.0`, `2500.0`, `3750.0`, `5000.0`) are drawn right inside the blue Income bar instead of cleanly below it.
3. **Bottom content clipped behind the quick-entry bar on Home:** When empty, the helper sentence (`"Record your first expense or income using the quick-entry bar below."`) gets cut off by the pinned quick-entry bar. Once transactions exist, the top of `"Recent transactions"` peeks behind that bottom bar before scrolling.
4. **Onboarding limit order:** The spending-limit setup places `Yearly limit` above `Monthly limit` instead of `Daily` -> `Monthly` -> `Yearly`.

---

## Screenshots

### Home (Dark Mode & Light Mode)

| Home — Dark Mode (`₹370` spent, `₹5,000` income) | Home — Light Mode (after deleting `Coffee`) |
| :---: | :---: |
| ![Home Dark](assets/s4meer-dev/home-dark.png) | ![Home Light](assets/s4meer-dev/home-light.png) |

### History & Calendar

| Transaction History (with `Coffee`, `s4meer-dev`, `Salary`) | Calendar View (Dec 24 marked) |
| :---: | :---: |
| ![History](assets/s4meer-dev/history.png) | ![Calendar](assets/s4meer-dev/calendar.png) |

### Delete Confirmation Flow

| Delete Dialog (`Cancel` / `Delete`) | History After Deleting `Coffee` |
| :---: | :---: |
| ![Delete Dialog](assets/s4meer-dev/delete-dialog.png) | ![After Delete](assets/s4meer-dev/after-delete.png) |

### Analytics & Settings

| Analytics (`Stats` in Dark Mode) | Settings (`Light` Theme Selected) |
| :---: | :---: |
| ![Analytics](assets/s4meer-dev/analytics.png) | ![Settings Light](assets/s4meer-dev/settings-light.png) |

---

## Screen Recording

A continuous screen recording demonstrating transaction creation (`Coffee`, `s4meer-dev`, `Salary`), History & Calendar navigation, delete confirmation (`Cancel` and `Delete`), Analytics, Friends, and Dark/Light theme switching is attached directly to the pull request description.

---

## Questions & Feedback

### 1. Which feature did you find most useful and why?
The quick-entry bar at the bottom of the Home screen was the nicest part to use. Typing something like `Coffee 120 #food` in one line and saving it straight away feels much quicker for everyday spending than opening a separate form every time.

### 2. What is one improvement you would suggest?
Fixing the Analytics chart styling in Dark Mode (making the legend labels light-colored and moving the axis numbers clear of the bar) and adding extra bottom padding on the Home screen so the empty-state text and recent transactions aren't cut off behind the quick-entry bar.

### 3. Did you encounter any unexpected behaviour while using the application?
No crashes happened during testing, and core add/history/delete/theme flows behaved reliably. The unexpected UI issues were the dark-on-dark labels in Analytics, the axis numbers overlapping the `Income vs Expenses` bar, the bottom clipping above the quick-entry bar on Home, and `Yearly limit` showing up before `Monthly limit` during onboarding.
