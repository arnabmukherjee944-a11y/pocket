# Pocket

**Offline expense tracking for Android.** Track accounts, plan a week around irregular income, and set aside money for goals in Indian rupees. Everything runs on your phone. No sign-up or bank connection required.

**[Download Pocket v0.21 APK](https://github.com/arnabmukherjee944-a11y/pocket/releases/download/v0.21/Pocket-0.21.apk)** · [Install or update](#install-on-android) · [User guide](docs/guide.md) · [Privacy](PRIVACY.md) · [Releases](CHANGELOG.md)

![Pocket navigation, My week showing ₹241 free to spend, and Savings showing ₹5,000 set aside from ₹20,000](docs/navigation.png)

*Illustrative layouts with sample amounts. A new installation starts with an empty ledger.*

## Install on Android

**Android 8.0 or later** · Preview release · Optional biometric unlock on supported Android 9+ devices

> **Already using Pocket?** Install over the existing app and choose **Update**. Keep the original app and its storage intact. Uninstalling or clearing storage erases your records. Pocket has no cloud backup, export or password reset. [Read the upgrade guide](docs/upgrading.md) if you see a signing conflict or an unexpected setup screen.

1. Download [Pocket-0.21.apk](https://github.com/arnabmukherjee944-a11y/pocket/releases/download/v0.21/Pocket-0.21.apk) on your phone and open it from **Files → Downloads**.
2. If prompted, allow **Install unknown apps** for the browser or file manager you used. You can turn that permission off again after installing.
3. Choose **Install** for a new copy or **Update** for an existing one. Open Pocket and look for **Pocket v0.21** on the welcome screen.
4. On first use, tap **Get started**, create a password of at least 10 characters and add your first account with its current balance.

<details>
<summary>Verify the downloaded APK</summary>

On Windows, run this in PowerShell from the download folder.

```powershell
Get-FileHash .\Pocket-0.21.apk -Algorithm SHA256
```

Compare the result with the published APK’s SHA-256.

```text
83d606059532b056c108d523d9617c80f3a65a408c92bc2373e24f0d31d73bce
```

[Release notes and source download](https://github.com/arnabmukherjee944-a11y/pocket/releases/tag/v0.21)

The Android package ID is `in.pocket.local` and the version code is `21`.

</details>

## What can I spend this week?

Suppose you have **₹20,000** in the bank and put **₹5,000** in the piggy bank. Your balance stays at ₹20,000. You have ₹15,000 outside savings before any bills or debts. Pocket uses your weekly plan to decide how much of that money to show as available this week.

| This week | Amount |
| --- | ---: |
| Planned from your existing balance | ₹200 |
| Income you actually recorded | +₹320 |
| Expenses | −₹279 |
| **Free to spend this week** | **₹241** |

The ₹200 is already in your account. Recording it as income would count it twice. The weekly figure is capped by your remaining weekly limit, if set, and by funds left after savings, bills and debts. [See the full calculation](docs/guide.md#my-week).

## Find your way around

| To do this | Open |
| --- | --- |
| Record income, expenses and transfers | **Home** or **☰ → Switch account** |
| Set the weekly amount or check last week | [My week](docs/guide.md#my-week) |
| Save money already in an account | [Savings → Piggy bank](docs/guide.md#saving-from-an-account) |
| Track a target, deadline and actual progress | [Goals](docs/guide.md#saving-from-an-account) |
| Keep a private note with its own optional amount | [Savings diary](docs/guide.md#savings-diary) |
| Track what you owe and who owes you | [People](docs/guide.md#how-budgeting-works) |
| Ask “Can I spend ₹100 on pizza?” | [Budget chat](docs/guide.md#budget-chat) or the floating ring |
| Enable biometrics, log out or delete an account | [Settings](PRIVACY.md) |

Pocket records transactions manually. It never transfers money at your bank. Check amounts before saving, as this preview cannot edit or delete individual posted transactions.

## Build from source

[Build and test instructions](CONTRIBUTING.md#build-from-source) · [Source ZIP for v0.21](https://github.com/arnabmukherjee944-a11y/pocket/releases/download/v0.21/Pocket-0.21-source.zip) · [Report an issue](https://github.com/arnabmukherjee944-a11y/pocket/issues/new/choose)

Pocket uses native Android views and Java, with a bundled [Three.js wallet](assets/wallet.html) on the welcome screen. The build scripts use the Android SDK directly. See the [source map](CONTRIBUTING.md#source-map) and [Three.js license](assets/three-LICENSE.txt).

Use fictional amounts and names in public reports. Never upload passwords, ledger files, keys or screenshots containing personal information.
