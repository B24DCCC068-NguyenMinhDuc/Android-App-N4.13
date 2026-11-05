# Carely Hospital — Android UI

Native Android Studio UI prototype built with Java and XML.

## Open in Android Studio

1. Open Android Studio.
2. Choose **Open**.
3. Select the `android-app` folder.
4. Allow Gradle to sync.
5. Run the `app` configuration on a Pixel 6a emulator or Android device.

## Structure

- `MainActivity.java` contains only simple role-switching and placeholder click listeners.
- `activity_main.xml` contains the shared header, role selector, dashboard host, and bottom navigation.
- `content_admin.xml`, `content_doctor.xml`, and `content_patient.xml` contain each role dashboard.
- `values/` and `drawable/` contain the shared visual design tokens.

The data is intentionally static so you can connect your own database, navigation, and business logic.
