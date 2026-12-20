# LifeSaver — Android APK Installation Guide

> **Download URL Status:** **Pending Upload (No public URL generated yet)**
> This environment does not have access to your GitHub repository credentials, GitHub CLI (`gh`), or your private release keystore (`my-upload-key.jks` / `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`). To avoid unverified links, no placeholder download URL has been inserted below.

## Verified Application Details

| Field | Value |
| :--- | :--- |
| **App Name** | `LifeSaver` |
| **Framework** | Native Android (Kotlin + Jetpack Compose + Material 3) |
| **Package ID (`applicationId`)** | `com.aistudio.lifesaver.blrxqk` |
| **Version** | `1.0` (`versionCode = 1`) |
| **Min Android SDK** | API 24 (Android 7.0+) |
| **Target Android SDK** | API 37 |
| **App Icon** | Custom adaptive crimson/white droplet icon configured |
| **Permissions** | `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_COARSE_LOCATION`, `POST_NOTIFICATIONS` |
| **Backend Integrations** | Firebase Firestore Enterprise, Google Sign-In (Credential Manager), Firebase AI Logic (Gemini) + App Check, OpenStreetMap (`osmdroid`) |
| **Local Debug APK Built Here** | `app/build/outputs/apk/debug/app-debug.apk` (**31 MB**, signed with debug keystore) |

## Public APK Download URL

Once uploaded to your existing GitHub repository's **Releases** page, replace the line below with your actual release asset URL (format: `https://github.com/<owner>/<repo>/releases/download/v1.0/LifeSaver-v1.0.apk`):

```text
Direct APK Download URL: [PENDING — Upload APK to GitHub Releases and paste verified link here]
```

## Steps to Build a Signed Release APK & Publish to GitHub Releases

### Option A — Export APK Directly from Google AI Studio
1. Open the **Settings / Export** menu in Google AI Studio and select **Generate APK / AAB**.
2. Download the generated APK file to your computer.
3. Upload it as a release asset under your existing GitHub repository (**Releases → Draft a new release → tag `v1.0` → attach APK → Publish release**).

### Option B — Build a Signed Release APK in Android Studio
1. Open your existing cloned repository in **Android Studio**.
2. Ensure `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` are present (keep all Firebase integrations intact).
3. Go to **Build → Generate Signed App Bundle / APK… → APK → Next**.
4. Create or select your **release keystore** (`.jks`), enter passwords, select the **`release`** build variant, and click **Create**.
5. **Important for Google Sign-In:** Register your **release keystore's SHA-1 and SHA-256** fingerprints in Firebase Console → Project `gen-lang-client-0989627460` → **Project Settings → Your Apps → `com.aistudio.lifesaver.blrxqk` → Add fingerprint** (currently only the debug keystore fingerprint is registered).
6. Locate the signed APK at `app/release/app-release.apk`.
7. In your existing GitHub repository, open **Releases → Create a new release**, tag it `v1.0`, attach `app-release.apk`, and click **Publish release**.
8. Right-click the uploaded APK asset → **Copy link address**, then replace the placeholder in this file and commit **only** `APP_INSTALLATION_LINK.md` to your existing repository.

## Android Phone Installation Instructions

1. Open the verified **Direct APK Download URL** on your Android phone browser (Chrome).
2. Confirm downloading the `.apk` file if your browser warns about unknown file types.
3. Tap the downloaded APK notification (or open it from your **Files / Downloads** app).
4. If prompted, tap **Settings → Allow from this source** for your browser or file manager.
5. Tap **Install**, then open **LifeSaver** and sign in with Google.
