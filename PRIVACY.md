# Pocket privacy and data controls

[Back to Pocket](README.md) · [Update safely](docs/upgrading.md)

## What stays on the phone

Pocket v0.21 uses manually entered account names, balances, transactions, debts, budgets, savings, goals and diary notes. It keeps these in the app’s encrypted ledger. The [manifest](AndroidManifest.xml) requests biometric access and disables Android backup. Pocket has no internet permission, cloud sync, advertising, analytics service or bank connection. The wallet animation uses bundled Three.js files.

[Budget chat](Coach.java) processes questions on the phone. It keeps up to 30 exchanges in memory and clears them when the session locks. It cannot change ledger entries.

## Access and recovery

- Records are encrypted locally with AES-GCM using a password-derived key. Android backup is disabled.
- Optional biometric unlock is under **☰ → Settings** on compatible Android 9+ phones. Anyone with an eligible biometric enrolled on the device may unlock the app. Keep your password for fallback.
- Pocket locks when the activity pauses or after two minutes of inactivity. **Settings → Log out** ends the session without deleting the ledger.
- Screenshots are allowed and saved outside the encrypted ledger. Use **☰ → Hide balances** before sharing and check for other private information.

Pocket appears in Recents and locks when you leave. Android 13 and later can hide the preview of your financial information while keeping the app in Recents.

Pocket has no password reset, export or recovery service. Keep your password safe and keep a separate record of information you cannot afford to lose. Screenshots, copied text and files shared outside Pocket are outside its protections.

The implementation is in [Vault.java](Vault.java), [Bio.java](Bio.java) and [Main.java](Main.java). The password and biometric paths unlock the same local ledger.

## Delete an account

Open **☰ → Settings → Data management → Delete account**. Choose the option that matches what you want to remove. Both are permanent and require the app password, even if you normally use biometrics.

### Remove one tracked bank account or wallet

1. Tap its name and check the balance, activity count and linked transfers.
2. Type **DELETE** and enter your Pocket password.
3. Tap **Delete this account**. You can use **Cancel** or Back before confirming.

Pocket removes the selected account and its activity from the ledger. Other accounts keep their balances. Linked transfers retain the amount, date and direction on the surviving side with a generic label. They do not count as income or expenses. The spending estimate updates from the remaining records. Savings linked to a removed account become **Unassigned**. Diary notes, goals, debts, settings and login stay in place, even if you remove the last account. The current chat clears.

### Erase the entire local profile

Under **Entire Pocket profile**, choose **Review full profile deletion**. Type **DELETE ALL**, enter your Pocket password and select **Erase all Pocket data**. Android clears the app’s data, including every account, diary note, budget, goal, debt, login and setting. Reopen Pocket to start fresh. There is no undo or cloud recovery.

Neither option closes an actual bank account or removes screenshots saved outside the app. If you only want to end the session, choose **Settings → Log out** instead.
