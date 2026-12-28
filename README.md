# Carely Hospital — Android UI

Native Android Studio UI prototype built with Java and XML.

## Open in Android Studio

1. Open Android Studio.
2. Choose **Open**.
3. Select the `android-app` folder.
4. Allow Gradle to sync.
5. Run the `app` configuration on a Pixel 6a emulator or Android device.

## Structure

- `app/src/main/java/com/carely/hospital/` contains the app's Java code, grouped into `admin/`, `doctor/`, `patient/`, and `data/` packages.
- Role-specific layouts are grouped under `app/src/main/res/admin_layout/layout/`, `doctor_layout/layout/`, and `patient_layout/layout/`. These resource roots are registered in `app/build.gradle` and still expose normal `R.layout.*` identifiers.
- Shared layouts and resources are under `app/src/main/res/common/` in standard `layout/`, `values/`, and `drawable/` folders.

The data is intentionally static so you can connect your own database, navigation, and business logic.
