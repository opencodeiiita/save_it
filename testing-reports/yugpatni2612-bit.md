# Application Testing & Feedback Report — save_it

- **GitHub Username:** [@yugpatni2612-bit](https://github.com/yugpatni2612-bit)
- **Device / Emulator:** Medium Phone API 37.0 Emulator (Android Studio)
- **Build Tested:** Debug APK (`main` branch)

---

## Features Explored
- Quick transaction entry for expenses (`Food`, etc.) and income
- Transaction history list and interactive calendar view
- Analytics screen with category-wise spending breakdown
- Light and Dark theme switching
- Transaction deletion confirmation dialog (`Cancel` and `Delete` actions)

---

## Testing Results

| Test Case | Action Performed | Expected Result | Status |
| :--- | :--- | :--- | :--- |
| Add Expense (`Coffee`) | Created ₹120 expense titled `Coffee` under `Food` | Entry saved and total balance updated | Pass |
| Add Expense (`yugpatni2612-bit`) | Created ₹250 expense titled `yugpatni2612-bit` | Entry saved with GitHub username visible | Pass |
| Record Income | Added ₹5,000 income transaction | Income logged and net balance updated | Pass |
| Transaction History & Calendar | Inspected transaction list and calendar view dates | Transactions displayed accurately by date | Pass |
| Analytics Screen | Opened analytics view to inspect category breakdown | Charts and totals matched entered dummy data | Pass |
| Light / Dark Mode | Switched theme between light and dark modes | UI adapted cleanly with readable contrast | Pass |
| Delete Confirmation Dialog | Opened delete dialog, tested **Cancel**, then **Delete** | Cancel preserved entry; Delete removed it | Pass |

---

## Bugs / Unexpected Behaviour Encountered
- <Write "None — all core flows worked smoothly during testing." OR describe any minor UI/UX issue you noticed>

---

## Screenshots
<!-- Upload screenshots to your GitHub PR description to get image URLs, then paste them here -->
<img width="1147" height="1467" alt="Screenshot 2026-12-15 122859" src="https://github.com/user-attachments/assets/6c0063c3-3bda-4153-8ce6-29ac5fcdb8d6" />
<img width="1230" height="1730" alt="Screenshot 2026-12-15 122646" src="https://github.com/user-attachments/assets/3c7f7f76-2ddf-44c0-bad6-32d8c62dd37c" />



---

## Questions & Feedback

1. **Which feature did you find most useful and why?**
   The quick text entry bar (like typing `120 coffee #food`) is super fast because it parses the amount, title, and category in one go without opening extra forms.

2. **What is one improvement you would suggest?**
   Adding a search bar and category filter on the main transaction history screen would make finding older transactions much quicker once the list grows.

3. **Did you encounter any unexpected behaviour while using the application?**
   No major bugs or crashes occurred during testing; adding income/expenses, switching themes, and the delete confirmation dialog all worked smoothly.
