NIOS DRIVE — Android Studio project
===================================
This is an Android app project (not an APK yet). It opens a full-screen landscape dashboard in an Android WebView.

Build an APK:
1. Install Android Studio on a computer.
2. Open the NIOSDrive folder in Android Studio.
3. Let Gradle sync and install the requested Android SDK (compile SDK 35).
4. Select Build > Build Bundle(s) / APK(s) > Build APK(s).
5. The debug APK is usually at app/build/outputs/apk/debug/app-debug.apk.

3D note:
The included car is an interactive 3D hatchback-style approximation built from 3D geometry. It is not an exact scan or CAD model of the 2023 Grand i10 Nios. Three.js is loaded from jsDelivr, so the first run needs an internet connection. Navigation, music and vehicle widgets are demo UI only; they are not connected to GPS, media sessions, Bluetooth or the car's ECU/OBD.
