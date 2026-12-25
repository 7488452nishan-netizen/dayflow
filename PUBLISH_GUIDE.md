# Publishing DayFlow (GitHub Releases, Website & Third-Party Stores)

This project is pre-configured to **build signed Android APKs in the cloud using GitHub Actions** — no local Android Studio installation required.

---

## Before Your First Public Release (Optional): Package ID

In `app/build.gradle.kts`, your current package ID is:

```kotlin
applicationId = "com.aistudio.dayflow.rtxkqm"
```

This works as-is on all third-party stores and sideloading. If you prefer a branded ID (e.g., `com.yourname.dayflow`), change `applicationId` **before** publishing `v1.0.0` (changing it later prevents existing users from upgrading in place).

---

## Step 1: Generate Your Private Release Keystore (One-Time)

Android requires every public APK to be digitally signed with your own private keystore.

1. If you don't have Java installed yet, install JDK 21 in PowerShell:
   ```powershell
   winget install EclipseAdoptium.Temurin.21.JDK
   ```
   *(Close and reopen PowerShell after installing.)*
2. Run the included keystore generator from `N:\Projects\DayFlow`:
   ```powershell
   cd N:\Projects\DayFlow
   powershell -ExecutionPolicy Bypass -File .\scripts\generate-keystore.ps1
   ```
3. **Back up `dayflow-release.jks` and your password** in a password manager / safe drive.
   - `*.jks` and `keystore-base64.txt` are already in `.gitignore` so they will never be pushed to GitHub.
   - Delete `keystore-base64.txt` after completing Step 3.

---

## Step 2: Push the Project to GitHub

1. Create a new repository on [github.com/new](https://github.com/new) (e.g., `dayflow`, **Public** if you want free GitHub Pages & public APK downloads).
2. Push this folder:
   ```powershell
   cd N:\Projects\DayFlow
   git config user.name "Your Name"
   git config user.email "you@example.com"
   git commit -m "Initial DayFlow Android release setup"
   git remote add origin https://github.com/<YOUR_USERNAME>/dayflow.git
   git push -u origin main
   ```

---

## Step 3: Add Signing Secrets to GitHub

In your GitHub repo, go to **Settings → Secrets and variables → Actions → New repository secret** and add these 4 secrets:

| Secret Name | Value |
|---|---|
| `KEYSTORE_BASE64` | Full contents of `keystore-base64.txt` |
| `STORE_PASSWORD` | Password you created in Step 1 |
| `KEY_ALIAS` | Alias you chose (default: `upload`) |
| `KEY_PASSWORD` | Same password as `STORE_PASSWORD` |

---

## Step 4: Build & Publish Your Signed Release APK

Either **push a version tag**:
```powershell
git tag v1.0.0
git push origin v1.0.0
```
**Or** run it manually from GitHub: **Actions → Build & Release Android APK → Run workflow**.

In ~3–5 minutes, GitHub Actions will:
- Build and sign `DayFlow-v1.0.0.apk`
- Generate `DayFlow-v1.0.0.apk.sha256`
- Publish both files automatically to **GitHub Releases**!

*(Tip: Want to test an APK on your phone before creating a keystore? Run the workflow manually with `build_type = debug` and `publish_release = false`, then download the APK from the workflow's Artifacts.)*

---

## Step 5: Launch Your Download Website

### Option A: Free GitHub Pages (Already Configured)
1. In your GitHub repo, go to **Settings → Pages**.
2. Under **Build and deployment → Source**, choose **GitHub Actions**.
3. Run the **Deploy Download Website to GitHub Pages** workflow (or push any edit to `docs/`).
4. Your site goes live at `https://<YOUR_USERNAME>.github.io/dayflow/` and **automatically fetches your latest GitHub Release APK**!

### Option B: Your Own Website / Netlify / Cloudflare Pages
1. Open `docs/index.html` and set:
   ```js
   const CONFIGURED_REPO = "<YOUR_USERNAME>/dayflow";
   ```
2. Upload/deploy the `docs/` folder to Netlify, Cloudflare Pages, Vercel, or any web host.

---

## Step 6: Publish the Signed APK to Third-Party Android Stores

Download `DayFlow-v1.0.0.apk` from your GitHub Release and upload it to any of these platforms:

| Platform | Developer Portal | Cost | Notes |
|---|---|---|---|
| **Uptodown** | [developers.uptodown.com](https://developers.uptodown.com/) | Free | Very popular for direct Android APKs; fast review |
| **APKPure** | [developer.apkpure.com](https://developer.apkpure.com/) | Free | High organic traffic; accepts signed APKs |
| **itch.io** | [itch.io/developers](https://itch.io/developers) | Free | Instant publishing; great for indie apps & tips |
| **Amazon Appstore** | [developer.amazon.com](https://developer.amazon.com/apps-and-games) | Free | Accepts standard Android APKs |
| **Samsung Galaxy Store** | [seller.samsungapps.com](https://seller.samsungapps.com/) | Free | Reaches Samsung Galaxy devices worldwide |

### Store Listing Checklist
- **App Name:** DayFlow
- **App Icon:** `docs/icon.jpg` (or `app/src/main/res/drawable/ic_dayflow_foreground.jpg`)
- **Min Android Version:** Android 7.0 (API 24)
- **Permissions:** Notifications, Exact Alarms, Boot Completed, Vibrate (No internet permission — highlight "100% Offline & Private" in your description!)
- **Screenshots:** Take 3–5 phone screenshots of Dashboard, Planner, Calendar, Habits, and Pomodoro screens once installed on your phone.
