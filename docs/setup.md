# Set up your computer

Do these steps in order. On Windows, run the commands on these pages in Git Bash or WSL.

## 1. Install Android Studio and get the code

1. Install Android Studio. On a Mac, run `brew install --cask android-studio`. Anywhere else, download it from https://developer.android.com/studio.
2. Open Android Studio, run the setup wizard, and accept the SDK licences.
3. Make a virtual phone: Device Manager → Pixel, with the newest stable Android that has Google Play.
4. Fork the repo on GitHub (the Fork button on https://github.com/Daily-Vipassana/anicca-app), then get your copy:

   ```bash
   git clone https://github.com/<your-github-name>/anicca-app.git
   cd anicca-app
   git remote add upstream https://github.com/Daily-Vipassana/anicca-app.git
   ```

   Before you start each change, get the latest `main` and make your branch from it:

   ```bash
   git fetch upstream
   git switch -c fix/<thing> upstream/main
   ```

5. In Android Studio: File → Open → the `anicca-app` folder.
6. Let the terminal use the Java that comes with Android Studio. The commands on these pages need it. On a Mac, add these two lines to `~/.zshrc`, then open a new terminal:

   ```bash
   export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
   export PATH="$JAVA_HOME/bin:$PATH"
   ```

   On Windows or Linux, set `JAVA_HOME` to the `jbr` folder inside the folder Android Studio is installed in, and add its `bin` folder to `PATH`.

## 2. Make your own Firebase project

Make your own free Firebase project before you run the app: follow [firebase-setup.md](firebase-setup.md). Sign-in and saving sessions need it.

## 3. Run the Android app

1. In Android Studio, press Run. The app opens on the virtual phone as "Anicca Debug".
2. In a terminal, in the `anicca-app` folder, run every check:

   ```bash
   scripts/verify.sh
   ```

   It ends with `✓ All checks passed` when everything works.

To run the end-to-end flows on the virtual phone too, install Maestro:

```bash
curl -fsSL "https://get.maestro.mobile.dev" | bash
```

Then add a Google account in the virtual phone's Settings, start it, and run `scripts/verify.sh --e2e`. It runs the Maestro flows your branch touches.

## 4. iPhone (needs a Mac)

1. Install Xcode 26.2 or later.
2. Put your `GoogleService-Info.plist` in `iosApp/Anicca/`, as [firebase-setup.md](firebase-setup.md) says.
3. Open `iosApp/iosApp.xcodeproj` in Xcode.

How to build and test it: [iosApp/README.md](../iosApp/README.md).

## 5. Turn on the commit check

1. Install gitleaks. On a Mac, run `brew install gitleaks`. Anywhere else, download it from https://github.com/gitleaks/gitleaks/releases.
2. In the `anicca-app` folder, run:

   ```bash
   git config core.hooksPath scripts/hooks
   ```

Before each commit, the check:

- refuses audio files, files over 2 MB, the two Firebase files and signing keys
- looks for passwords and keys in your changes, with gitleaks
- checks the formatting, if the commit has Kotlin files (`.kt` or `.kts`)

If the formatting check fails, run `./gradlew spotlessApply` and commit again.

## 6. Settings and secrets for CI and releases

Every setting and secret CI and the releases use is listed in [environment.md](environment.md).
