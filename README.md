# HiveLedger

Offline beekeeping manager with hive inspections, Varroa logs, and exports.

**Package ID:** `app.hiveledger.android` · **License:** `GPL-3.0-or-later` · **100% Offline & FOSS**

## Features

- Multi-apiary and multi-hive organization with queen lineage and status tracking
- Glove-friendly rapid inspection entry with brood, stores, temperament, and queen-sighting checklists
- Varroa mite count logging (alcohol wash, sugar roll, sticky board) with threshold alerts
- Treatment logs with honey-super withdrawal period safety guardrails
- Inspection photo attachments and optional GPS apiary coordinates
- Local inspection and treatment follow-up reminders
- Seasonal analytics plus PDF and CSV record exports
- Zero network access: INTERNET and ACCESS_NETWORK_STATE permissions are explicitly removed at build time
- Camera is used only for attaching hive inspection photos locally
- Location is optional and used only to record apiary GPS coordinates on-device
- Notifications and exact-alarm permissions power local beekeeping task reminders

## Privacy & Permissions

- `CAMERA`: Attach hive and frame inspection photos locally.
- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION`: Optional GPS tagging for apiary sites.
- `POST_NOTIFICATIONS` / `RECEIVE_BOOT_COMPLETED` / `SCHEDULE_EXACT_ALARM`: Local inspection and treatment reminders.
- **No network permissions**: `INTERNET` and `ACCESS_NETWORK_STATE` are stripped at build time.

- `dependenciesInfo` is disabled (`includeInApk = false`, `includeInBundle = false`) so no encrypted Google Play dependency metadata block is embedded in release APKs.
- Zero Google Play Services, Firebase, analytics, ads, or proprietary SDKs.

## Local Development & Signed APK Build

> Neither signing keystores nor built APKs are ever tracked by git (protected by `.gitignore`).

1. **Generate a release keystore (one-time per app):**
   ```bash
   ./scripts/generate-keystore.sh
   ```
   This creates `signing/hiveledger-release.jks` and `keystore.properties` locally (both gitignored) and prints your SHA-256 certificate fingerprint. Back up the `.jks` file and passwords safely.

2. **Build a signed release APK locally:**
   ```bash
   ./scripts/build-local-release.sh
   ```
   The verified APK and `.sha256` checksum are written to `./dist/` (gitignored).

3. **Run unit tests or debug build (no keystore required):**
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```

## Automated GitHub Actions Release

1. Push this app directory as its own GitHub repository.
2. Add the 4 signing secrets to **Settings → Secrets and variables → Actions** (or run `./scripts/setup-github-secrets.sh`):
   - `KEYSTORE_BASE64`: Base64-encoded `.jks` keystore (`base64 -w 0 signing/hiveledger-release.jks`)
   - `STORE_PASSWORD`: Keystore password
   - `KEY_ALIAS`: Signing key alias (default: `hiveledger`)
   - `KEY_PASSWORD`: Key password
3. Tag and push a release:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
   `.github/workflows/release.yml` runs unit tests, builds and signs the release APK, verifies the signature and zero-`INTERNET` manifest policy, and publishes `hiveledger-v1.0.0.apk` + `.sha256` on GitHub Releases.

## Store & Fastlane Metadata

Fastlane metadata is ready at `fastlane/metadata/android/en-US/`:
- `title.txt`, `short_description.txt`, `full_description.txt`
- `changelogs/1.txt` (add `<versionCode>.txt` on future releases)
- `images/icon.png` (512×512 PNG) and `images/featureGraphic.png` (1024×500 PNG)
- `images/phoneScreenshots/` — **add 2–8 PNG/JPG screenshots here** (e.g., `1.png`, `2.png`, ...) after installing your built APK, then delete `.gitkeep`.

> **Ready to publish:** `applicationId`, `namespace`, and all source packages are already unified as `app.hiveledger.android` with zero manual code changes required. Once published, never change `app.hiveledger.android` or your signing key.

## Documentation

- [Privacy Policy](PRIVACY.md) — zero-network guarantee and permission breakdown
- [Changelog](CHANGELOG.md) — release history

## License

This project is licensed under `GPL-3.0-or-later`. See [LICENSE](LICENSE) for the full text.
