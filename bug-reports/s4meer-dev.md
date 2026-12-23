# Bug Report — s4meer-dev

### 1. Bug Title
No Add IOU button on Friends & IOUs screen

### 2. Bug Description
When I open the **Friends & IOUs** screen from the Home screen, it shows the message **"No IOUs yet"** and **"Tap + Add IOU to get started"**. However, there is no `+` button or Floating Action Button anywhere on the screen, so it is not possible to add a new friend or IOU.

### 3. Steps to Reproduce
1. Open the **save_it** app (after completing onboarding) so you are on the Home screen.
2. Tap the **Friends** shortcut card on the Home screen.
3. On the **Friends & IOUs** screen, look for the `+ Add IOU` button or try scrolling/tapping around the screen to add an IOU.

### 4. Expected Behaviour
A `+ Add IOU` button or Floating Action Button should appear on the **Friends & IOUs** screen. Tapping it should open the `AddFriendSheet` bottom sheet so the user can add a friend and track what they owe or are owed.

### 5. Actual Behaviour
The screen stays on the empty state (*"No IOUs yet"* / *"Tap + Add IOU to get started"*) with no button or FAB visible anywhere, so `AddFriendSheet` can never be opened.

### 6. Impact
Users cannot use the **Friends & IOUs** feature at all from the UI. Adding friends, tracking IOUs, settling debts, and seeing friend balances on the Home shortcut card all stay unusable.

### 7. Possible Root Cause
- In `app/src/main/java/com/phi/nance/ui/screens/friends/FriendsScreen.kt` (around lines 66–75), `FriendsScreen` does not define its own `floatingActionButton` in its `Scaffold`. Instead, it passes `viewModel::showAddSheet` to `onRegisterFabAction` expecting the parent `Scaffold` to show the FAB.
- In `app/src/main/java/com/phi/nance/ui/navigation/NavGraph.kt` (around lines 129–148 and line 181), the parent `Scaffold` has no `floatingActionButton`, and line 181 calls `FriendsScreen(onRegisterFabAction = {})` with an empty lambda, so the add-IOU action is never wired or rendered.
- `app/src/main/java/com/phi/nance/ui/screens/home/HomeSections.kt` (around line 381) exposes the **Friends** shortcut card on Home, which navigates users straight into this screen.

### 8. Suggested Solution
- Render a `FloatingActionButton` (calling `viewModel::showAddSheet`) directly inside `FriendsScreen`'s own `Scaffold`, or store the callback from `onRegisterFabAction` in `NavGraph` and render a `floatingActionButton` inside `NavGraph`'s `Scaffold` whenever it is non-null.

### 9. Testing Environment
- **Device / Emulator:** OPPO CPH2527 (Physical Phone)
- **Android Version:** Android 15 (API 35)
- **Tested Commit Hash:** `f915fcd` (`f915fcd37078fda0c35fca448c078788020337cb` on `upstream/main`)

### 10. Proof of Discovery
- **Screen Recording (`friends_iou_bug.mp4`):** https://github.com/user-attachments/assets/c6e7ff43-10e6-46bc-9a7a-9094475dda7d
- **Screenshot (`friends_bug_screen.png`):** https://github.com/user-attachments/assets/f501fdf9-31d7-4b78-80d1-7f96856de576
