# Nabla DocScan

Android document scanner that uses the phone camera to scan multiple pages, automatically crops and enhances them, generates a PDF, and uploads it to a configurable OneDrive folder.

---

## Features

- **Multi-page scanning** — continuous capture with ML Kit Document Scanner (up to 50 pages per session, no extra taps per page)
- **Auto-crop** — document edge detection built into ML Kit
- **Image enhancement** — lighting and contrast correction via adaptive thresholding
- **PDF generation** — Android `PdfDocument` API; auto-rotates landscape pages, scales to A4
- **Best-effort OCR** — text recognition via ML Kit Text Recognition (Latin script)
- **OneDrive upload** — authenticated via Microsoft MSAL; simple PUT for files < 4 MB, chunked upload session for larger files
- **Review screen** — thumbnail grid preview with per-page delete before upload
- **Custom filename** — editable PDF name before upload (default: `YYYY-MM-DD_scan`)
- **Folder picker** — browse and select target OneDrive folder in Settings
- **Auto-upload toggle** — optionally upload automatically after scan processing
- **OCR toggle** — enable/disable OCR in Settings

---

## Requirements

- Android 8.0+ (API 26+)
- Google Play Services (required for ML Kit)
- Microsoft personal account with OneDrive
- Azure AD app registration (shared across Nabla apps — see below)

---

## Build

### 1. Clone

```bash
git clone https://github.com/Nabla-Consulting/nabla-docscan.git
cd nabla-docscan
```

### 2. Create `local.properties`

```properties
sdk.dir=/path/to/Android/Sdk
msal.clientId=<YOUR_AZURE_CLIENT_ID>
```

> `local.properties` is git-ignored and never committed.

### 3. Create `msal_config.json`

Copy the template and fill in your values:

```bash
cp msal_config.template.json app/src/main/res/raw/msal_config.json
```

```json
{
  "client_id": "<YOUR_AZURE_CLIENT_ID>",
  "authorization_user_agent": "DEFAULT",
  "redirect_uri": "msauth://com.nabla.scan/<YOUR_SIGNATURE_HASH>",
  "account_mode": "SINGLE",
  "broker_redirect_uri_registered": false,
  "authorities": [
    {
      "type": "AAD",
      "audience": { "type": "PersonalMicrosoftAccount" }
    }
  ]
}
```

### 4. Build

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/com.nabla.scan-debug.apk
```

### 5. Signed release build

Point `release.signingProperties` in `local.properties` at a file outside the repo with `storeFile`,
`storePassword`, `keyAlias` and `keyPassword`. Microsoft sign-in checks the signing certificate, so the release
key needs its own redirect URI in the Azure app registration, in `app/src/release/res/raw/msal_config.json`
(git-ignored) and in `msalSignaturePath` in `app/build.gradle.kts`. Then run `./gradlew assembleRelease`.

A release APK can't update a debug install (different key): uninstall the debug one first, which clears the
app's data.

---

## Azure AD App Registration

1. Go to [Azure Portal → App Registrations](https://portal.azure.com/#blade/Microsoft_AAD_IAM/ActiveDirectoryMenuBlade/RegisteredApps)
2. Open (or create) the shared Nabla app registration
3. Navigate to **Authentication → Add a platform → Android**
4. Package name: `com.nabla.scan` (the Kotlin code stays in `com.nabla.docscan`)
5. Signature hash (debug):
   ```bash
   keytool -exportcert -alias androiddebugkey \
     -keystore ~/.android/debug.keystore \
     | openssl sha1 -binary | openssl base64
   ```
6. Copy the generated redirect URI into `msal_config.json`

---

## Usage

1. Open the app — ML Kit scanner launches automatically
2. Scan pages (camera shutter only — no extra taps per page)
3. Tap **Finished** in the scanner
4. Set the PDF filename (default: `YYYY-MM-DD_scan`)
5. Tap **Review** to preview thumbnails and delete individual pages
6. Tap **Finished** to process and upload to OneDrive
7. After upload the UI resets for the next scan

### OneDrive Folder

Go to **Settings** (gear icon) to:
- Sign in / sign out with your Microsoft account
- Select the target OneDrive folder
- Toggle auto-upload
- Toggle OCR

---

## Project Structure

```
app/src/main/
├── kotlin/com/nabla/docscan/
│   ├── DocScannerApp.kt              # Application class (Hilt)
│   ├── di/
│   │   └── AppModule.kt              # Hilt dependency graph
│   ├── model/
│   │   └── ScanResult.kt             # Data models
│   ├── repository/
│   │   ├── OneDriveRepository.kt     # Graph API upload (simple PUT + chunked session)
│   │   └── PreferencesRepository.kt  # DataStore settings
│   ├── usecase/
│   │   ├── EnhanceImageUseCase.kt    # Adaptive thresholding
│   │   ├── GeneratePdfUseCase.kt     # Android PdfDocument (A4, auto-rotate, letterbox)
│   │   └── OcrUseCase.kt             # ML Kit text recognition (best-effort)
│   ├── viewmodel/
│   │   ├── ScanViewModel.kt
│   │   └── SettingsViewModel.kt
│   └── ui/
│       ├── scan/ScanActivity.kt      # Main screen
│       ├── review/ReviewActivity.kt  # Thumbnail preview + delete
│       └── settings/SettingsActivity.kt
└── res/
    ├── raw/msal_config.json          # MSAL configuration (git-ignored)
    └── xml/file_paths.xml            # FileProvider paths
```

---

## Tech Stack

| Component | Library |
|-----------|---------|
| Camera / Scanning | ML Kit Document Scanner |
| OCR | ML Kit Text Recognition |
| Image enhancement | Android Bitmap + Canvas |
| PDF generation | Android `PdfDocument` API |
| Auth | MSAL 5.x |
| Storage | Microsoft Graph API (OkHttp) |
| DI | Hilt |
| Image loading | Coil |
| Architecture | MVVM + Repository + UseCase |

---

## Security Notes

**Client ID in source:** `msal_config.json` contains the Azure AD client ID. This is intentional — the client ID is not a secret by itself. OAuth flows can only complete if the redirect URI matches, and the redirect URI includes your APK's **signature hash** (tied to your keystore). An attacker with your client ID cannot authenticate without your keystore.

**Permissions:**

| Permission | Why |
|------------|-----|
| `CAMERA` | Document scanning |
| `INTERNET` | OneDrive upload via Graph API |
| `READ_MEDIA_IMAGES` (API 33+) | Access scanned images |

---

## Version

`1.0`

---

## License

Private / personal use.
