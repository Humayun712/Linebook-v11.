# Build Linebook APK with GitHub Actions

1. Create a **public or private** GitHub repository named `Linebook`.
2. Upload the **contents** of this folder to the repository root (the `app`, `gradle`, `.github` folders and Gradle files should be at the top level; do not upload the outer `Linebook` folder as an extra nested directory).
3. Commit to the `main` branch.
4. Open the repository's **Actions** tab. Select **Build Linebook APK** and click **Run workflow** if it has not started automatically.
5. Wait for the workflow to finish with a green check.
6. Open that workflow run, scroll to **Artifacts**, and download `linebook-debug-apk`.
7. Extract the downloaded artifact ZIP. It contains `app-debug.apk`. Transfer it to your Android phone and tap it to install. Android may ask you to allow installs from that file manager/browser.

The workflow builds a debug APK, suitable for personal testing and installation. It is not a Play Store release-signed APK.
