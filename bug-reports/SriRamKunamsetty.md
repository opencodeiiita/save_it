# Bug Report — SriRamKunamsetty

### 1. Bug Title
Decimal spending cap gets cut off to a whole number when reopening Settings

### 2. Bug Description
When I enter a decimal value in the **Daily cap (INR)** field under **Settings → Spending Caps** (for example `150.75`), the input accepts it without any validation error. After tapping **Save**, leaving Settings, and coming back to Settings, the field drops the `.75` part and shows only `150`.

### 3. Steps to Reproduce
1. Open `save_it` and go to **Settings → Spending Caps**.
2. In **Daily cap (INR)**, type `150.75` and tap **Save**.
3. Leave Settings and reopen **Settings**.
4. Check the value shown in **Daily cap (INR)**.

### 4. Expected Behaviour
The **Daily cap (INR)** field should still display `150.75` after reopening Settings, because decimal values up to 2 places are allowed by the input parser.

### 5. Actual Behaviour
The decimal part (`.75`) is lost and the field displays `150`. (Yearly cap remained `1000000` and Monthly cap remained `100000`.)

### 6. Impact
Users who set decimal spending caps (paise/cents) see a lower whole-number cap when they return to Settings. If they tap **Save** again without retyping the decimals, they can accidentally overwrite their saved cap with the truncated value.

### 7. Possible Root Cause
In `app/src/main/java/com/phi/nance/ui/screens/settings/SettingsScreen.kt` (around line 251), `CapField` initializes the text field state with `current.toLong().toString()`. Converting `Double` to `Long` drops everything after the decimal point.

### 8. Suggested Solution
Use the existing helper `formatAmountForInput(current)` from `app/src/main/java/com/phi/nance/ui/util/Formatters.kt` (lines 43–45) instead of `current.toLong().toString()` when pre-filling `CapField`.

### 9. Testing Environment
- **Device / Emulator:** `vivo V2318`
- **Android Version:** `Android 16 (API 36)`
- **App Version:** `Save.it v1.0`
- **Tested Commit Hash:** `f915fcd`

### 10. Proof of Discovery

#### Before saving (`150.75` entered with no error)
![Before saving 150.75](assets/SriRamKunamsetty/issue111_step1_typed.png)

#### After reopening Settings (`150` — `.75` truncated)
![After reopening Settings shows 150](assets/SriRamKunamsetty/issue111_step2_truncated.png)

#### Screen Recording
Attached to the PR description (`issue111_cap_truncation.mp4`).
