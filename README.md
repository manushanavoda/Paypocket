# PayPocket – Android Studio Project

**Student:** H.F Manusha Navoda Fonseka  
**Student No:** GWU/HICT/2022/30  
**Module:** HICT 31033 – Mobile App Individual Project

## Technology
- Java
- Native Android SDK (minimum Android 7.0 / API 24)
- SQLite via `SQLiteOpenHelper` (offline local storage)
- XML layout for the main application shell; screens and dialogs are built in Java

## Included features
1. Personal income and expense records with category, note and date.
2. Monthly category budget limits and spending progress.
3. Shared wallets/groups with comma-separated member names.
4. Shared expense entry with equal, custom-amount and percentage splits.
5. Net group balances and greedy debt simplification (suggested `A pays B` transfers).
6. Financial overview and category-wise expense analytics.

## Open in Android Studio
1. Extract `PayPocket.zip` to a folder.
2. Open Android Studio → **Open** → select the extracted `PayPocket` folder (the folder containing `settings.gradle`).
3. Allow Gradle sync and install the Android SDK platform requested by Android Studio (compile SDK 35).
4. Select an emulator or Android phone and press **Run**.

The project uses Android Gradle Plugin 8.7.3. Android Studio may prompt to download the matching Gradle distribution and SDK components. No Firebase account, API key or internet permission is required.

## Important notes
- All data is stored in the app's private SQLite database on the device. Uninstalling the app or clearing its storage removes the data.
- Group member names are entered manually; this prototype does not invite real users or synchronize data between phones.
- Budgets and analytics currently summarize all recorded expenses, rather than filtering by calendar month. The budget label represents a monthly target, but month-based filtering is a suitable next enhancement.
- This is an educational budgeting tool, not a bank wallet or payment application. It does not transfer money or connect to bank accounts.
- Custom split values must add up to the total bill; percentage values must add up to 100%.

## Database tables
`transactions`, `budgets`, `groups_tbl`, `group_expenses`, `splits`.
