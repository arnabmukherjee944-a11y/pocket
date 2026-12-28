# Pocket

An offline Android expense tracker for people who use more than one bank account or cash wallet. Record income, expenses and transfers in Indian rupees, then see how much you can spend after bills and savings goals. Pocket works without a sign-up, bank connection or internet permission.

**[Download Pocket v0.11 for Android](https://github.com/arnabmukherjee944-a11y/pocket/releases/download/v0.11/Pocket-0.11.apk)** · [Release notes and checksums](https://github.com/arnabmukherjee944-a11y/pocket/releases/tag/v0.11) · [Build from source](#build-from-source)

> **Preview release** for Android 8.0 or later. Try sample data first. Pocket has no password reset, cloud sync, backup or export. Uninstalling the app or clearing its storage deletes the local ledger.

![Pocket dashboard and open navigation drawer with illustrative balances](docs/navigation.png)

*Design preview with sample data. The app starts with an empty ledger.*

## Install on Android

1. Open the [v0.11 release](https://github.com/arnabmukherjee944-a11y/pocket/releases/tag/v0.11) on your Android phone.
2. Under **Assets**, download **Pocket-0.11.apk**. The source archives are for developers.
3. Tap the download notification or open **Files → Downloads** and select the APK.
4. If Android asks for permission, open **Settings** from the prompt and allow **Install unknown apps** for the browser or file manager you used. Return to the installer.
5. Choose **Install**, then **Open**. If you temporarily allowed installs from that source, turn the permission off again.

**Updating an existing installation?** Install the APK over your current version. Choose **Update** when prompted. If Android reports a signing conflict, stop and check which build you have. Uninstalling to resolve the conflict will erase your records.

<details>
<summary>Verify the downloaded APK</summary>

On Windows, run this in PowerShell from the download folder.

```powershell
Get-FileHash .\Pocket-0.11.apk -Algorithm SHA256
```

The expected SHA-256 for the published v0.11 APK is

```text
ce60d7b5fa8ed88b60df5dbd0c8786459004f70f18968b1f90fe15076866506c
```

The Android package ID is `in.pocket.local` and the version code is `11`.

</details>

## Your first five minutes

1. Tap **Get started** and create a password of at least 10 characters. Keep it somewhere safe, even if you enable biometrics later.
2. Choose **Add account**. Enter a nickname and your current balance. Use **☰ → Add account** for additional bank accounts or cash.
3. Use **Expense**, **Income** or **Transfer** on Home. A transfer between your accounts leaves your combined balance unchanged.
4. Open **☰ → Savings**. Set a monthly limit that includes both spending and savings. Enter unpaid bills separately within that limit.
5. Open **☰ → Goals → New goal**. Choose a name, target amount and deadline. Tap **Save** on the goal whenever you set money aside. **Release** reverses an allocation.

Pocket records amounts manually. It never moves money at your bank. Review entries before saving because this preview does not support editing or deleting individual posted transactions.

## Delete an account

Open **☰ → Settings → Data management → Delete account**. Choose the option that matches what you want to remove. Both are permanent and require the app password, even if you normally use biometrics.

### Remove one tracked bank account or wallet

1. Tap its name and check the balance, activity count and linked transfers.
2. Type **DELETE** and enter your Pocket password.
3. Tap **Delete this account**. You can use **Cancel** or Back before confirming.

Pocket removes the selected account and its activity from the ledger. Other accounts keep their balances. Linked transfers retain the amount, date and direction on the surviving side with a generic label. They do not count as income or expenses. The spending estimate updates from the remaining records. Goals, debts, settings and login stay in place, even if you remove the last account. The current chat clears.

### Erase the entire local profile

Under **Entire Pocket profile**, choose **Review full profile deletion**. Type **DELETE ALL**, enter your Pocket password and select **Erase all Pocket data**. Android clears the app’s data, including every account, budget, goal, debt, login and setting. Reopen Pocket to start fresh. There is no undo or cloud recovery.

Neither option closes an actual bank account or removes screenshots saved outside the app. If you only want to end the session, choose **Settings → Log out** instead.

## How budgeting works

Pocket compares the remaining monthly budget with the cash you have available and uses the smaller amount. It then reserves unpaid bills and the contributions still needed for this month’s goals.

| Calculation | What Pocket counts |
| --- | --- |
| Remaining budget | Monthly limit minus recorded expenses and new savings this month |
| Available cash | Combined account balance minus all savings and debts you owe |
| Available to spend | Lower of the two amounts above, minus unpaid bills and remaining goal contributions |

For example, with ₹12,000 of budget left, ₹15,000 available in your accounts after reserves, ₹2,000 of unpaid bills and ₹3,000 still due for goals, the spending estimate is **₹7,000**.

- **Bills** carry over until you change them. Reduce the reserve as bills are paid.
- **People** tracks amounts owed in either direction and supports partial payments. Exclude these debts from the bills field. Record any actual bank transaction separately. Money other people owe you does not increase available cash.
- **Goals** show what you have actually allocated, how much remains and the daily pace for the current month. Setting a target alone does not count as saving.

## Budget chat

Tap the floating gradient ring or choose **☰ → Budget chat**. Try “Can I spend ₹800?”, then “What about half?” or “Why?”. You can also ask “How much have I saved for Date night?” after creating that goal.

The assistant uses an on-device English intent classifier and calculations based on the ledger. It handles a limited range of budget questions, can misunderstand a request and never changes your records. Chat keeps up to 30 exchanges in memory and clears when the app locks.

## Privacy and access

- Records are encrypted locally with AES-GCM using a password-derived key. Android backup is disabled.
- Optional biometric unlock is under **☰ → Settings** on compatible Android 9+ phones. Anyone with an eligible biometric enrolled on the device may unlock the app. Keep your password for fallback.
- Pocket locks when the activity pauses or after two minutes of inactivity. **Settings → Log out** ends the session without deleting the ledger.
- Screenshots are allowed and saved outside the encrypted ledger. Use **☰ → Hide balances** before sharing and check for other private information.

## Build from source

The included Windows scripts call the Android SDK tools directly. You need Git, PowerShell 7.3+, JDK 21, Android SDK Platform 35 and Android SDK Build-Tools 35.0.0. Set `JAVA_HOME` to your JDK and `ANDROID_HOME` to the SDK root. The default SDK location is `%LOCALAPPDATA%\Android\Sdk`.

```powershell
git clone https://github.com/arnabmukherjee944-a11y/pocket.git
Set-Location pocket
./test.ps1
./build.ps1
```

For a custom SDK location, run `./build.ps1 -SdkRoot 'D:\Android\Sdk'`. The output is `build/Pocket.apk`. The script signs it with a local development key generated under `.local/` and verifies the signature. Keep that key private. It cannot update the published APK because the signing certificates differ. Use a separate device or emulator for local builds.

The JVM tests cover account removal, linked transfers, balance calculations, encrypted storage, migration, savings goals, debt repayments, chat follow-ups and double-Back timing. Hardware biometrics, gestures and full Android UI behavior still need device testing.

| Source | Responsibility |
| --- | --- |
| [Main.java](Main.java), [SideMenu.java](SideMenu.java) | Native Android screens, navigation and chat UI |
| [Ledger.java](Ledger.java), [Plan.java](Plan.java) | Transactions, debts, budgets and savings goals |
| [Coach.java](Coach.java) | Local question matching and budget calculations |
| [Vault.java](Vault.java), [Bio.java](Bio.java) | Encrypted storage and biometric key protection |
| [assets/wallet.html](assets/wallet.html) | Interactive Three.js welcome screen |

The wallet bundles Three.js 0.160.1 locally. See the [Three.js MIT license](assets/three-LICENSE.txt).
