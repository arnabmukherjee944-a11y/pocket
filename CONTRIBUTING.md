# Working on Pocket

[Install the published APK](README.md#install-on-android) · [User guide](docs/guide.md) · [Upgrade guide](docs/upgrading.md)

## Build from source

Use Windows with PowerShell 7.3+, JDK 21, Android SDK Platform 35 and Android SDK Build-Tools 35.0.0. Git is only needed to clone the repository. Set `JAVA_HOME` to your JDK directory and `ANDROID_HOME` to the SDK root. The default SDK location is `%LOCALAPPDATA%\Android\Sdk`. You can run the JVM tests with just PowerShell and the JDK.

For current development, clone the repository and run the scripts from its root.

```powershell
git clone https://github.com/arnabmukherjee944-a11y/pocket.git
Set-Location pocket
./test.ps1
./build.ps1
```

For the exact v0.21 source, download [Pocket-0.21-source.zip](https://github.com/arnabmukherjee944-a11y/pocket/releases/download/v0.21/Pocket-0.21-source.zip) from the release and use these commands instead.

```powershell
Expand-Archive ./Pocket-0.21-source.zip -DestinationPath ./PocketLocal
Set-Location ./PocketLocal/Pocket
./test.ps1
./build.ps1
```

For a custom SDK location, run `./build.ps1 -SdkRoot 'D:\Android\Sdk'`. The output is `build/Pocket.apk`. The script signs it with a local development key generated under `.local/` and verifies the signature. Keep that key private. It cannot update the supplied APK because the signing certificates differ. Use a separate device or emulator for local builds.

The JVM tests cover account removal, linked transfers, balance calculations, encrypted storage, migration, independent amounts on individual diary entries, weekly allocations, weekly reviews, variable income, piggy bank allocations, monthly history, savings goals, debt repayments, chat follow-ups and double-Back timing. Hardware biometrics, gestures and full Android UI behavior still need device testing.

## Before proposing changes

- Use fictional test data. Exclude local keys, APKs, ledgers, private notes and personal screenshots from commits and reports.
- Keep money in integer paise. Test transfers, savings releases and limits with multiple accounts and zero income. Check that savings never post expenses or change spending limits.
- For changes to stored records, test encrypted sample ledgers from older versions, then save and reopen them. Check that note amounts, text, account balances and goal progress survive.
- For UI changes, check compact and landscape screens, hidden balances, the app switcher and the password fallback. Document which devices or emulators you used.
- Describe the behavior before and after the change, the tests you ran and any checks still pending.

For a bug report, include the Pocket and Android versions, steps using fake amounts, and expected and observed results. If reporting an upgrade issue, include the previous version and whether Android offered **Update**. Keep sensitive details out of public issues.

## Source map

| Source | Responsibility |
| --- | --- |
| [Main.java](Main.java), [SideMenu.java](SideMenu.java) | Native Android screens, navigation and chat UI |
| [Ledger.java](Ledger.java), [Plan.java](Plan.java) | Transactions, debts, budgets and savings goals |
| [Coach.java](Coach.java) | Local question matching and budget calculations |
| [Vault.java](Vault.java), [Bio.java](Bio.java) | Encrypted storage and biometric key protection |
| [BackGuard.java](BackGuard.java) | Timing for double-Back exit confirmation |
| [Test.java](Test.java), [PlanTest.java](PlanTest.java) | JVM regression tests and migration checks |
| [AndroidManifest.xml](AndroidManifest.xml) | Package, version, permissions and Android activity settings |
| [assets/wallet.html](assets/wallet.html) | Interactive Three.js welcome screen |

The wallet bundles Three.js 0.180.1 locally. See the [Three.js MIT license](assets/three-LICENSE.txt).
