# Pocket

An offline Android expense tracker for people who use more than one bank account or cash wallet. Record income, expenses and transfers in Indian rupees, then track your monthly budget and the cash you have set aside separately. Pocket works without a sign-up, bank connection or internet permission.

**[Download Pocket v0.21 for Android](https://github.com/arnabmukherjee944-a11y/pocket/releases/download/v0.21/Pocket-0.21.apk)** · [Release notes and checksums](https://github.com/arnabmukherjee944-a11y/pocket/releases/tag/v0.21) · [Installation steps](#install-on-android) · [Build from source](#build-from-source)

> **Preview release** for Android 8.0 or later. Try sample data first. Pocket has no password reset, cloud sync, backup or export. Uninstalling the app or clearing its storage deletes the local ledger.

![Pocket dashboard and open navigation drawer with illustrative balances](docs/navigation.png)

*Design preview with sample data. The app starts with an empty ledger.*

## Install on Android

1. Open the [v0.21 release](https://github.com/arnabmukherjee944-a11y/pocket/releases/tag/v0.21) on your Android phone.
2. Under **Assets**, download **Pocket-0.21.apk**. The source archives are for developers.
3. Tap the download notification or open **Files → Downloads** and select the APK.
4. If Android asks for permission, open **Settings** from the prompt and allow **Install unknown apps** for the browser or file manager you used. Return to the installer.
5. Choose **Install**, then **Open**. If you temporarily allowed installs from that source, turn the permission off again.

**Updating an existing installation?** Install the APK over your current version. Choose **Update** when prompted. If Android reports a signing conflict, stop and check which build you have. Uninstalling to resolve the conflict will erase your records.

After updating, open Pocket from the launcher. Look for **Pocket v0.21** on the welcome screen. After unlocking, check the account and diary counts in **☰ → Settings**. If Pocket unexpectedly asks you to create a new password, stop and check that you opened the same app in the same Android profile. Keep the original app and storage intact.

Pocket appears in Recents and locks when you leave. Android 13 and later can hide the preview of your financial information while keeping the app in Recents. The welcome screen shows the wallet’s opening frame until the 3D animation is ready. With animations turned off, the still wallet remains tappable.

<details>
<summary>Verify the downloaded APK</summary>

On Windows, run this in PowerShell from the download folder.

```powershell
Get-FileHash .\Pocket-0.21.apk -Algorithm SHA256
```

The expected SHA-256 for the published v0.21 APK is

```text
83d606059532b056c108d523d9617c80f3a65a408c92bc2373e24f0d31d73bce
```

The Android package ID is `in.pocket.local` and the version code is `21`.

</details>

## Your first five minutes

1. Tap **Get started** and create a password of at least 10 characters. Keep it somewhere safe, even if you enable biometrics later.
2. Choose **Add account**. Enter a nickname and your current balance. Use **☰ → Add account** for additional bank accounts or cash.
3. Use **Expense**, **Income** or **Transfer** on Home. A transfer between your accounts leaves your combined balance unchanged.
4. Open **☰ → Savings → Edit budget**. Leave the custom spending limit blank to follow income. Enter any bills that remain unpaid this month.
5. In **Savings → Piggy bank → Add money**, choose the account where the money sits. Enter an amount from that account’s available balance. This works even with zero income or an exhausted budget. Tap **Set aside**.
6. Open **☰ → Goals → New goal** and choose a name, target and deadline. Tap **Add money** on the goal, choose an account and enter how much to set aside. **Release** makes those funds available again.

### Savings diary

Open **☰ → Savings diary → New note**. Choose today or an earlier date, type a title or note, enter an optional amount in rupees and tap **Save note**. Saved entries appear newest first. Tap an entry to read, edit or delete it. Use **Hide balances** to hide note text as well as amounts. Save before leaving Pocket because unsaved writing is cleared when it locks.

Each note displays its own optional amount in the list and detail view. To change or remove it, open **Edit note**, update or clear the amount and tap **Save note**. Pocket keeps diary amounts separate. They have no combined total, account link or effect on balances, savings, spending limits or goals.

### My week

Open **☰ → My week** or tap **My week** on Home. Each week runs Monday through Sunday in the phone’s local time.

- **From balance** sets aside up to ₹200 each Monday from money already in your accounts. The amount renews weekly. Unused money remains in the accounts without adding to next week’s allowance. Pocket records no income or expense for this allocation. Log actual spending as an expense once.
- **Add income** records earnings whenever you get paid. There are no assumed shifts or weekend entries.
- **Edit weekly plan** changes the amount from your balance starting this week. Set it to zero to use earnings only. The optional spending limit applies only to this week. Expenses count against it. Deposits into goals and the piggy bank leave both spending limits intact.
- **Free to spend this week** starts with the weekly amount from your balance plus actual income since Monday. Pocket subtracts this week’s expenses. Savings reduce the available account funds only once, leaving the weekly plan intact. The result cannot fall below zero or exceed the remaining weekly limit or available funds after savings, bills and debts.
- **Outside this week** shows the rest of your account funds after removing savings, bills, debts and the amount still available to spend this week.
- For example, ₹200 from your balance plus ₹320 of earnings minus ₹279 spent leaves **₹241** for this week with sufficient unallocated funds. Only ₹320 counts as income. The monthly spending budget remains separate.
- **Weekly review** shows the amount left from the weekly allocation and earnings after expenses and positive net savings, capped by account funds after reserves. Choose a destination, select an account, edit the suggested figure and tap **Set aside**. You can skip or reopen a skipped review. A deposit made during a review counts on the day you confirm it, even for **Last week**.
- Home offers a review on Sunday and a reminder on Monday if there is still a suggestion. These appear inside the app. You can review either week at any time.

### Upgrading from v0.17 through v0.20

Install v0.21 over your existing copy. Upgrading directly from v0.17 preserves each individual amount and drops its old account allocation. Any funds reserved through that link become available again. v0.18 stored only dates, titles and text. If v0.18 already removed an amount, Pocket cannot recover it from that file. Tap **Add amount** on the relevant note to enter it again. Numbers inside the text are left as written. Upgrading from v0.19 or v0.20 keeps per-note amounts.

### Upgrading from v0.16

Install v0.21 over v0.16 and unlock as usual. Your existing ledger stays in place and the diary starts empty. Saved diary entries are encrypted alongside your other records.

### Upgrading from v0.14 or v0.15

Install v0.21 over your existing copy. The saved allowance setting becomes your weekly allocation from existing funds. Previous allowance receipts stay in the ledger. Any allowance already recorded this week counts toward the allocation so it cannot be counted twice. Changes made in **My week → Edit weekly plan** apply from this week onward.

### Upgrading from v0.12 or v0.13

Install v0.21 over your existing copy. The percentage reminder has been removed. Existing balances, goals, bills, monthly limits and piggy bank funds are retained. Earlier versions recorded savings by month, so the weekly savings breakdown starts with this update. Prior income entries appear as other income. The app cannot identify previous home allowances automatically.

### Upgrading directly from v0.11

Your previous limit and bills apply to the month you first unlock v0.21. To switch immediately, go to **Savings → Edit budget → Use income instead of a custom limit** and tap **Save budget**. Existing goal savings appear as **Unassigned** because the old app only recorded the total. They remain included in savings. Release and re-add them to identify their account.

Pocket records amounts manually. It never moves money at your bank. Review entries before saving because this preview does not support editing or deleting individual posted transactions.

## Delete an account

Open **☰ → Settings → Data management → Delete account**. Choose the option that matches what you want to remove. Both are permanent and require the app password, even if you normally use biometrics.

### Remove one tracked bank account or wallet

1. Tap its name and check the balance, activity count and linked transfers.
2. Type **DELETE** and enter your Pocket password.
3. Tap **Delete this account**. You can use **Cancel** or Back before confirming.

Pocket removes the selected account and its activity from the ledger. Other accounts keep their balances. Linked transfers retain the amount, date and direction on the surviving side with a generic label. They do not count as income or expenses. The spending estimate updates from the remaining records. Savings linked to a removed account become **Unassigned**. Goals, debts, settings and login stay in place, even if you remove the last account. The current chat clears.

### Erase the entire local profile

Under **Entire Pocket profile**, choose **Review full profile deletion**. Type **DELETE ALL**, enter your Pocket password and select **Erase all Pocket data**. Android clears the app’s data, including every account, diary note, budget, goal, debt, login and setting. Reopen Pocket to start fresh. There is no undo or cloud recovery.

Neither option closes an actual bank account or removes screenshots saved outside the app. If you only want to end the session, choose **Settings → Log out** instead.

## How budgeting works

The monthly budget follows recorded income, including any credits already posted in earlier versions. Opening balances and transfers are excluded. Earning ₹20,000 and earmarking ₹4,000 leaves the income-based budget at ₹20,000. You choose how much to save each time.

| Calculation | What Pocket counts |
| --- | --- |
| Spending limit | Full recorded monthly income or your custom limit for this month |
| Remaining budget | Spending limit minus expenses and unpaid bills this month |
| Unallocated after savings, bills and debts | Combined balance minus piggy bank savings, goal savings, unpaid bills and debts you owe, with a minimum of zero |
| Net saved | Piggy bank and goal additions minus releases during the month |

**Savings → Monthly history** shows the last 12 months. Older versions stored just the latest contribution month per goal, so earlier history may be incomplete. Custom limits and unpaid bills reset each month.

**Piggy bank and goals** earmark money inside your recorded accounts. For example, setting aside ₹1,500 from a ₹10,000 account leaves the balance at ₹10,000 with ₹8,500 unallocated. You can use existing funds even with no budget or after reaching your spending limit. The same funds cannot be allocated twice. You can still log actual expenses and transfers, so review the amounts set aside if you spend those funds.

- **Bills** apply to the current month. Reduce the reserve as bills are paid.
- **People** tracks amounts owed in either direction and supports partial payments. Exclude these debts from the bills field. Record any actual bank transaction separately. Money other people owe you does not increase available cash.
- **Goals** show what you have actually allocated, how much remains and the daily pace for the current month. Setting a target alone does not count as saving.

## Budget chat

Tap the floating gradient ring or choose **☰ → Budget chat**. Try “Weekly review”, “Free to spend” or “Can I spend ₹100 on pizza?”, then “What about half?” or “Why?”. You can also ask “How much have I saved for Date night?” after creating that goal.

The assistant uses an on-device English intent classifier and calculations based on the ledger. It handles a limited range of budget questions, can misunderstand a request and never changes your records. Chat keeps up to 30 exchanges in memory and clears when the app locks.

## Privacy and access

- Records are encrypted locally with AES-GCM using a password-derived key. Android backup is disabled.
- Optional biometric unlock is under **☰ → Settings** on compatible Android 9+ phones. Anyone with an eligible biometric enrolled on the device may unlock the app. Keep your password for fallback.
- Pocket locks when the activity pauses or after two minutes of inactivity. **Settings → Log out** ends the session without deleting the ledger.
- Screenshots are allowed and saved outside the encrypted ledger. Use **☰ → Hide balances** before sharing and check for other private information.

## Build from source

Download [Pocket-0.21-source.zip](https://github.com/arnabmukherjee944-a11y/pocket/releases/download/v0.21/Pocket-0.21-source.zip) for the commands below. If you cloned this repository, start in its root directory and run just the two scripts.

The included Windows scripts call the Android SDK tools directly. You need Git, PowerShell 7.3+, JDK 21, Android SDK Platform 35 and Android SDK Build-Tools 35.0.0. Set `JAVA_HOME` to your JDK and `ANDROID_HOME` to the SDK root. The default SDK location is `%LOCALAPPDATA%\Android\Sdk`.

```powershell
Expand-Archive ./Pocket-0.21-source.zip -DestinationPath ./PocketLocal
Set-Location ./PocketLocal/Pocket
./test.ps1
./build.ps1
```

For a custom SDK location, run `./build.ps1 -SdkRoot 'D:\Android\Sdk'`. The output is `build/Pocket.apk`. The script signs it with a local development key generated under `.local/` and verifies the signature. Keep that key private. It cannot update the supplied APK because the signing certificates differ. Use a separate device or emulator for local builds.

The JVM tests cover account removal, linked transfers, balance calculations, encrypted storage, migration, independent amounts on individual diary entries, weekly allocations, weekly reviews, variable income, piggy bank allocations, monthly history, savings goals, debt repayments, chat follow-ups and double-Back timing. Hardware biometrics, gestures and full Android UI behavior still need device testing.

| Source | Responsibility |
| --- | --- |
| [Main.java](Main.java), [SideMenu.java](SideMenu.java) | Native Android screens, navigation and chat UI |
| [Ledger.java](Ledger.java), [Plan.java](Plan.java) | Transactions, debts, budgets and savings goals |
| [Coach.java](Coach.java) | Local question matching and budget calculations |
| [Vault.java](Vault.java), [Bio.java](Bio.java) | Encrypted storage and biometric key protection |
| [assets/wallet.html](assets/wallet.html) | Interactive Three.js welcome screen |

The wallet bundles Three.js 0.180.1 locally. See the [Three.js MIT license](assets/three-LICENSE.txt).
