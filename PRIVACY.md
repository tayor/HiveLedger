# Privacy Policy — HiveLedger

**HiveLedger** (`app.hiveledger.android`) is built to be **100% offline-first and zero-network**.

## Data Collection

- **Zero data collected**: HiveLedger does not collect, transmit, sell, or share any personal data, usage analytics, crash reports, advertising identifiers, or telemetry.
- **Zero network access**: `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE` are explicitly stripped from the merged Android manifest at build time (`tools:node="remove"`), verified automatically in CI/release checks.
- **Zero proprietary SDKs**: The app contains no Google Play Services, Firebase, analytics, or ad SDKs. Google Play's encrypted `DEPENDENCY_INFO_BLOCK` is disabled in Gradle (`dependenciesInfo { includeInApk = false; includeInBundle = false }`).

## Local Storage & Backups

Android Cloud Auto Backup is disabled (`allowBackup="false"` and `<cloud-backup>` excluded). All apiary logs, inspection records, and photos are stored locally; full backup archives, CSVs, and PDFs are generated strictly on-device.

## Android Permissions Used

- **`android.permission.CAMERA`**: Capture hive inspection and brood frame photos locally.
- **`android.permission.ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION`**: Optional one-tap GPS coordinate capture for apiary locations (stored only on-device).
- **`android.permission.POST_NOTIFICATIONS`**: Deliver local hive inspection and Varroa treatment reminders.
- **`android.permission.RECEIVE_BOOT_COMPLETED`**: Restore scheduled local apiary reminders after device reboot.
- **`android.permission.SCHEDULE_EXACT_ALARM`**: Trigger time-sensitive local hive treatment withdrawal and inspection alarms accurately.

## Verification

Because HiveLedger is free and open-source software (`GPL-3.0-or-later`), anyone can audit the source code and inspect the built APK manifest with `aapt2 dump badging` to confirm that no network permissions or trackers are present.
