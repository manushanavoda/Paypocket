PAYPOCKET FIREBASE BUILD - SETUP NOTES

1. Open this PayPocket folder in Android Studio.
2. The supplied google-services.json is already copied into app/google-services.json.
3. This project uses applicationId PayPocket.Android because that is the exact package name registered in the supplied Firebase configuration. Java namespace remains com.example.paypocket.
4. In Firebase Console > Authentication > Sign-in method, enable Email/Password.
5. In Firebase Console > Firestore Database, create a database.
6. In Firestore > Rules, paste the contents of firestore.rules and Publish.
7. Sync Gradle, then Run.

Features added: Firebase email/password registration and login, password reset, logout, per-user Firestore backup and restore for transactions, budgets, groups, group expenses and split records. The existing local SQLite data is restored from the signed-in user's Firestore snapshot when logging in. New records are saved locally and the user's snapshot is uploaded to Firestore.

Important limitations: group member names are currently labels in one user's group wallet; this is not yet a multi-account invitation/collaboration feature. The app currently stores the user's app data in one Firestore document for this coursework prototype; large-scale production use should move each record to its own document/subcollection. If you already have important records in the old local-only build, they are not automatically uploaded until added/saved after this Firebase-enabled version is installed.

Do not share passwords. Keep Firestore rules published as supplied.
