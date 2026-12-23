# Bug Report — s4meer-dev

### 1. Bug Title
Add IOU button missing from the Friends & IOUs screen

### 2. Bug Description
When I open the **Friends & IOUs** screen from the Home page, it displays the messages **"No IOUs yet"** and **"Tap + Add IOU to get started"**. But there is no `+` button or FAB visible on the screen. Because of this, users have no way to add friends or create new IOUs.

### 3. Steps to Reproduce
1. Open the **save_it** app and complete the onboarding process.
2. Go to the Home screen and tap the **Friends** shortcut.
3. Once the Friends & IOUs screen opens, look for the `+ Add IOU` button.
4. Notice that no button is available to add a friend or IOU.

### 4. Expected Behaviour
The Friends & IOUs screen should have a visible `+ Add IOU` button or Floating Action Button. When tapped, it should open the `AddFriendSheet` bottom sheet, allowing users to add a friend and start tracking their IOUs.

### 5. Actual Behaviour
The screen only shows the empty-state message **"No IOUs yet"** and **"Tap + Add IOU to get started"**, but the actual button is missing. As a result, users cannot open the `AddFriendSheet` or add anything.

### 6. Impact
This makes the entire Friends & IOUs feature unusable from the app. Users cannot add friends, create IOUs, track pending payments, settle debts, or check their friends' balances.

### 7. Possible Root Cause
- In `FriendsScreen.kt` (around lines 66–75), the screen passes `viewModel::showAddSheet` through `onRegisterFabAction` instead of displaying its own Floating Action Button.
- In `NavGraph.kt` (around lines 129–148), the parent Scaffold does not define a `floatingActionButton`. Also, around line 181, `FriendsScreen` is called with an empty callback `{}`, so the Add IOU action is never connected.
- In `HomeSections.kt` (around line 381), the Friends shortcut is available on the Home screen and takes users directly to the Friends & IOUs screen, where the button is missing.

### 8. Suggested Solution
The simplest fix would be to add a Floating Action Button directly inside the `FriendsScreen` Scaffold and connect it to `viewModel::showAddSheet`.

Another option is to properly connect `onRegisterFabAction` in `NavGraph` and use the parent Scaffold to display the FAB whenever the Friends screen is open.

### 9. Testing Environment
- **Device / Emulator:** OPPO CPH2527 (Physical Device)
- **Android Version:** Android 15 (API 35)
- **Tested Commit:** `f915fcd` (`f915fcd37078fda0c35fca448c078788020337cb` on `upstream/main`)

### 10. Proof of Discovery
- **Screen Recording (`friends_iou_bug.mp4`):** https://github.com/user-attachments/assets/c6e7ff43-10e6-46bc-9a7a-9094475dda7d
- **Screenshot (`friends_bug_screen.png`):** https://github.com/user-attachments/assets/f501fdf9-31d7-4b78-80d1-7f96856de576
