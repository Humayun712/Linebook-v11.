# Build Linebook 1.2 APK with GitHub Actions

## Updating your existing Linebook repository

1. Extract the downloaded Linebook 1.2 project ZIP on your computer.
2. Open your existing GitHub repository and click **Code**.
3. Open the repository's `Linebook` folder.
4. Click **Add file → Upload files**.
5. On your computer, open `Linebook-main/Linebook` from the extracted ZIP and select everything inside it (`app`, `gradle`, `gradlew`, `build.gradle.kts`, `settings.gradle.kts`, the keystore, and the other project files).
6. Drag those contents into the GitHub upload area. They should replace files at matching paths inside the existing `Linebook` folder.
7. Do not delete or replace the repository-root `.github/workflows/android.yml` file. The existing workflow is already configured to build from `./Linebook`.
8. Commit the uploaded changes to the `main` branch.

## Download the APK

1. Open the repository's **Actions** tab.
2. Open the new **Build Linebook APK** run (it starts after the commit), or select the workflow and click **Run workflow**.
3. Wait for a green check.
4. Open the successful run, scroll to **Artifacts**, and download `linebook-debug-apk`.
5. Extract that ZIP. It contains `app-debug.apk`. Transfer it to your Android phone and install it.

The APK is a debug build for personal installation and testing, not a Play Store release.

## Updating the installed app

This project keeps the Linebook 1.1 debug signing key and increments the version to 1.2. If your existing 1.1 APK was built from the same private repository project, Android should let you install 1.2 over it without uninstalling, preserving your books and likes. Keep the GitHub repository private because it contains the development signing key.
