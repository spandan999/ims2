# NSIT Portal (Android)

Two tabs: Portal (https://imsnsit.org/imsnsit/) and Notices (https://www.imsnsit.org/imsnsit/notifications.php).

## Build the APK
1. Install Android Studio (Koala or newer, bundles JDK 17).
2. File > Open > select this NsitPortal folder and let Gradle sync finish.
3. Run on a phone (USB debugging on) or an emulator.
4. For a shareable APK: Build > Build Bundle(s) / APK(s) > Build APK(s).
   Output: app/build/outputs/apk/debug/app-debug.apk

## Features
- Bottom tabs; each tab keeps its own page, scroll position and login session
- Pull down to refresh, progress bar, Retry screen when offline
- Back goes back in the page, then to the Portal tab, then exits
- PDFs/downloads open in your phone viewer; non-imsnsit links open in the browser
