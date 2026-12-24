# Bug Report: Notification-Detected Transactions do not appear on the user's account tab

## 1. Bug Description

When a transaction is detected through save_it's notification-listening feature and confirmed by the user, the transaction appears in the **All** tab but does not appear on the user's account tab


## 2. Steps to Reproduce

1. Launch save_it and complete setup so that a user account is set up.
2. Manually grant save_it notification access, there is an option in the settings menu.
3. There are 2 tabs, the All tab and the user's account tab named after the user.
4. Trigger a notification like "Rs 500 paid to Zomato" maybe through whatsapp or sms from another phone.
5. Make sure when the notification is recieved, save it is open.
6. Open the All tab and verify that the new transaction is present.
7. Select the user's account tab.
8. Verify that the same transaction is missing from the user's account transaction list.

## 3. Expected Behaviour

A notification-detected transaction that is confirmed by the user should be assigned to a valid account(as more than one account is supported).It should then appear in both the All tab and the user account tab.

## 4. Actual Behaviour

The confirmed notification-detected transaction appears in the All tab, but cannot be seen in the user's account tab.
The Notification is properly detected since the transaction appears in the All tab.

## 5. Impact

- Users cannot find notification-detected transactions in their individual account history.
- The transaction is not included in the selected account's transaction list.
- This may also lead to users seeing incomplete/incorrect account records and account-level financial summaries.

## 6. Possible Root Cause

The source-code investigation points to the notification-confirmation flow in `ui/navigation/NavGraph.kt`.

When the user confirms a detected transaction, the code calls `addTransaction` with a `Transaction` similar to:

```kotlin
addTransaction(
    Transaction(
        amount   = amt,
        title    = editTitle.ifBlank { "Expense" },
        category = editCategory.name.lowercase(),
        type     = if (editIsExpense) TransactionType.EXPENSE
                   else TransactionType.INCOME
    )
)
```

No `accountId` is supplied in this constructor call which default to the value of zero.
The notification-confirmed transaction receives `accountId = 0`.

The transaction is included when All is selected, because that selection does not filter the transaction list. It is excluded when the user's individual account is selected, because its stored `accountId` is `0` rather than that account's ID. Which is why it only appears in the All tab as account ids start from 1.

## 7. Suggested Solution

The notification-confirmation form should make sure that the transaction is assigned to one account and correctly updated in memory.

## 8. Testing Environment

- **Device:** Motorola Edge 60 Pro
- **Android Version:** 17
- **Tested Commit Hash:** b7282f1

