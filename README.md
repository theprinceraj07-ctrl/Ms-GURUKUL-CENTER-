# M. S. Gurukul Centre — Fee Tracker App

This is a complete, ready-to-build Android app. It is the same student
profile + fee tracker app as the web version, but it saves every student's
data right on the phone (no internet, no account, nothing sent anywhere).

The app itself is the single file `app/src/main/assets/www/index.html` —
plain HTML/CSS/JavaScript, storing data in the phone's IndexedDB. The rest
of this project is just the small Android wrapper that opens that page
full-screen and lets it use the phone's photo/camera picker.

## Turning this into an installable .apk

You need something that has the Android build tools (this project cannot
be compiled on a phone, or on a plain computer with no Android tooling).
Two ways to get the .apk:

### Option A — Android Studio (if you or someone you know has a computer)
1. Install **Android Studio** (free, from developer.android.com) — it comes
   with everything needed.
2. Open this folder as a project ("Open" → select the `GurukulApp` folder).
3. Let it finish syncing, then go to **Build → Build Bundle(s)/APK(s) → Build APK(s)**.
4. The finished file appears at `app/build/outputs/apk/debug/app-debug.apk`.
   Copy that file to the phone and tap it to install (Android will ask you
   to allow "install unknown apps" once — allow it just for this file).

### Option B — Let GitHub build it for you (no developer tools needed)
This project already includes a ready-made `.github/workflows/build-apk.yml`
file. If this project is pushed to a GitHub repository (even a free account),
GitHub's own servers will automatically compile the APK every time code is
pushed, with no local setup at all. The finished `app-debug.apk` shows up
under that push's "Actions" run, as a downloadable build artifact named
`gurukul-fee-tracker-apk`.

## Notes
- `minSdk` is set to 26 (Android 8.0, released 2017) and up — covers
  essentially every phone in real use today.
- No internet permission is requested — the app never goes online.
- Photos are resized and stored directly with each student's record, so
  everything (including photos) lives in one place on the phone.
