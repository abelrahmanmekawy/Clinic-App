# Carely

Carely is a small hospital app for Android. A patient can request an appointment, keep a list of their doctors, save notes about medical records, call an emergency number, and browse a list of additional hospital services with prices.

It is a **prototype**: everything is stored on the phone, and nothing is sent to a hospital or a server.

## Features

| Screen | What it does |
| --- | --- |
| **Home** | Cards for Book appointment, My doctors, Medical records and Emergency, plus a bottom menu (Home, Book, Doctors, Records, SOS). |
| **Book appointment** | A form (name, doctor or specialty, preferred date, reason). The request is saved on the device only. |
| **My doctors** | Add doctors by name and specialty and see the saved list. |
| **Medical records** | Save simple notes (title and details) about health documents. |
| **Emergency / SOS** | Opens the phone dialer with the emergency number already typed. The number is set to `123` in `MainActivity.java`. Change it before real use. |
| **Additional services** | A pop-up list of 8 services (first aid kit, thermometer, wheelchair, balloons, flowers, blanket, face masks, room upgrade) with prices in EGP. |

The service pictures are saved into the phone's gallery, in the `Pictures/Carely` album, using MediaStore. On Android 9 and older the app asks for storage permission first. If a picture can't be loaded from the gallery, the built-in picture is shown instead.

## Privacy note

Notes, doctors and appointment requests are kept in the app's private storage on the device (`SharedPreferences`). Do not use this prototype for real patient data until secure storage and access controls are added.

## Tech

* Java, with the Android SDK only (no third-party libraries)
* Min SDK 23 (Android 6.0), target and compile SDK 35
* Android Gradle Plugin 8.13.2, Gradle 8.13 (through the included wrapper)
* Package: `com.carely.hospital`

## Run it

1. Install [Android Studio](https://developer.android.com/studio) and open this folder (`File > Open`).
2. Wait for Gradle to sync. Android Studio creates `local.properties` with your SDK path by itself.
3. Pick an emulator or a phone with USB debugging on, and press **Run**.

Or from the command line, with the Android SDK installed:

```
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Project layout

```
app/src/main/java/com/carely/hospital/
    MainActivity.java      home screen, bottom menu, services pop-up, emergency call
    FeatureActivity.java   appointment, doctors and records screens
    ServiceGallery.java    saves and reads the service pictures through MediaStore
app/src/main/res/
    layout/                screens, cards and the services list
    drawable/              card backgrounds and menu icons
    drawable-nodpi/        the logo and the service pictures
    values/                colors, strings and theme
```
