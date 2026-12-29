# Updating Pocket

[Download the signed APK](https://github.com/arnabmukherjee944-a11y/pocket/releases/download/v0.21/Pocket-0.21.apk) · [Install instructions and checksum](../README.md#install-on-android)

**Updating an existing installation?** Install the APK over your current version. Choose **Update** when prompted. If Android reports a signing conflict, stop and check which build you have. Uninstalling to resolve the conflict will erase your records.

After updating, open Pocket from the launcher. Look for **Pocket v0.21** on the welcome screen. After unlocking, check the account and diary counts in **☰ → Settings**. If Pocket unexpectedly asks you to create a new password, stop and check that you opened the same app in the same Android profile. Keep the original app and storage intact.

## If records look missing

- Check the installed version in **Settings**. Make sure you are using the same Android user or work profile as before.
- Open **☰ → Switch account → All accounts** to remove the filter on Home.
- Open **☰ → Show balances** if the diary is hidden. Check **Savings diary** for the notes and **Settings** for the saved note count.
- If a note has its text but no amount, check the v0.18 note below. A new installation cannot retrieve data erased by uninstalling or clearing storage.
- If installation fails, keep the current copy installed. The signed GitHub APK and locally built APKs normally use different keys.

## Changes by previous version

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
