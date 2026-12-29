# Pocket releases

This log covers published Android builds. See the [upgrade guide](docs/upgrading.md) for changes in the intermediate local builds.

## [v0.21](https://github.com/arnabmukherjee944-a11y/pocket/releases/tag/v0.21)

[Download APK](https://github.com/arnabmukherjee944-a11y/pocket/releases/download/v0.21/Pocket-0.21.apk) · [Changes since v0.11](https://github.com/arnabmukherjee944-a11y/pocket/compare/v0.11...v0.21)

- Added weekly planning from existing balances and actual income, optional limits, weekly reviews and spending checks in chat.
- Added a piggy bank, account-specific goal contributions, target dates and monthly savings history. Savings reduce available account funds once. Weekly and monthly spending limits stay intact.
- Added a savings diary with an optional amount on each entry. Diary amounts have no effect on balances or budgets.
- Updated the welcome wallet to show a matching first frame during startup. Added the installed version to the welcome screen and account and note counts to Settings.
- Restored Pocket to Android Recents while keeping automatic locking.

**Upgrade note** — The local v0.18 build stored diary text without separate amounts. Updating preserves amounts that still exist. Missing amounts must be re-entered.

## [v0.11](https://github.com/arnabmukherjee944-a11y/pocket/releases/tag/v0.11)

Added password-confirmed removal of one tracked account and a separate option to erase the local profile. Transfers retain the surviving account’s balance when the other account is removed.

## [v0.10](https://github.com/arnabmukherjee944-a11y/pocket/releases/tag/v0.10)

First public Android preview with manual tracking across accounts, a navigation drawer, local budget chat, password protection and build scripts.
