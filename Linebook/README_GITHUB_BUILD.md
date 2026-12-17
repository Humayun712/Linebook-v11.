# Build DoomScroll Reader 1.3 APK with GitHub Actions

## Update your existing GitHub repository

1. Extract this project ZIP on your laptop.
2. Open your existing GitHub repository and click **Code**.
3. Open the repository's `Linebook` folder.
4. Click **Add file → Upload files**.
5. On your laptop, open `DoomScroll-Reader/Linebook` from the extracted ZIP and select everything inside it (`app`, `gradle`, `gradlew`, `build.gradle.kts`, `settings.gradle.kts`, and the keystore).
6. Upload those contents into the existing GitHub `Linebook` folder, replacing files at matching paths.
7. Keep the repository-root `.github/workflows/android.yml` file unchanged. The existing workflow builds from `./Linebook` and uploads the artifact as `linebook-debug-apk`.
8. Commit the uploaded changes to the `main` branch.

## Build and download

1. Open the repository's **Actions** tab.
2. Open the new **Build Linebook APK** run, or select it and click **Run workflow**.
3. Wait for a green check.
4. Open the successful run, scroll to **Artifacts**, and download `linebook-debug-apk`.
5. Extract the artifact ZIP. It contains `app-debug.apk`. Transfer that APK to your Android phone and install it.

## Upgrade notes

- Application ID remains `com.linebook.app`; the project keeps the same debug signing keystore and increments to version 1.3. Android should install it over the compatible 1.2 build without uninstalling.
- Keep the GitHub repository private because it contains the development signing key.
- The launcher name is now **DoomScroll Reader**.
- The APK is a debug build for personal installation and testing, not a Play Store release.
