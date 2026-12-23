# Make your own Firebase project

The app signs people in with Google and saves their sessions in Firestore, both from Firebase. You make your own free Firebase project (the Spark plan) and put its two settings files in the repo.

You need Android Studio and the code on your computer first: step 1 of [setup.md](setup.md).

## 1. Make the project

1. Go to https://console.firebase.google.com and sign in with your Google account.
2. Click Create a project. Give it any name.
3. Google Analytics is optional. Either choice works.
4. Write down the project ID shown under the name. You need it in step 6.

## 2. Turn on Google sign-in

1. In the left menu: Build → Authentication → Get started.
2. Sign-in method → Google.
3. Turn on Enable, pick your email as the support email, and click Save.

Do this before you download the settings files below. The files only hold what sign-in needs once Google sign-in is on.

## 3. Make the Firestore database

1. In the left menu: Build → Firestore Database → Create database.
2. Pick any location.
3. Pick Start in production mode, and click Create. Step 6 replaces its rules with the app's own.

## 4. Add the Android app

1. Get the SHA-1 of your computer's debug key. In a terminal, run:

   ```bash
   keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
   ```

   Copy the line that starts with `SHA1:`. If it says the file does not exist, build the app once to make the key, from the `anicca-app` folder, then run `keytool` again:

   ```bash
   scripts/google-services.sh && ./gradlew assembleDebug
   ```

2. In the Firebase console, click Project Overview, then Add app → Android.
3. Android package name: `com.dalmia.anicca.debug`.
4. Debug signing certificate SHA-1: paste the SHA-1 from step 1.
5. Click Register app, then Download google-services.json.
6. Put the file at `app/google-services.json`. If a file is already there, replace it. `scripts/google-services.sh`, which `scripts/verify.sh` runs, puts a sample file there when yours is missing. Google sign-in does not work with the sample file.

## 5. Add the iPhone app (needs a Mac)

1. In the Firebase console, click Project Overview, then Add app → Apple (iOS+).
2. Apple bundle ID: `com.dalmia.anicca`.
3. Click Register app, then Download GoogleService-Info.plist.
4. Put the file at `iosApp/Anicca/GoogleService-Info.plist`.

The iPhone app does not start without this file.

## 6. Publish the Firestore rules

The rules in `firestore.rules` let each person read and write only their own sessions and settings. You need Node.js (https://nodejs.org).

From the `anicca-app` folder, run once:

```bash
cd firebase/rules-test && npm ci && npx firebase login && cd ../..
```

Then, with your project ID from step 1:

```bash
scripts/deploy-rules.sh <your-project-id>
```

It ends with `Deploy complete!` when it worked.

## Check it worked

1. In Android Studio, press Run.
2. On the welcome screen, tap Continue with Google and pick your account.
3. The first time, the app asks for your language. Then it opens Home.

If it shows "Could not sign in, try again":

- The SHA-1 is missing, or you downloaded `google-services.json` before you added it or before you turned on Google sign-in.
- Fix: in the Firebase console, go to Project settings (the gear next to Project Overview) → General → Your apps → the Android app. Click Add fingerprint and paste the SHA-1 if it is not there. Then download `google-services.json` again, replace `app/google-services.json`, and press Run.
