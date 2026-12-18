
# Velouross IMS

An Android inventory management application built in Kotlin and Jetpack Compose for **Velouross**, a handmade natural-stone jewellery maker. It helps record finished pieces with photos, track materials from a shared catalogue, and manage stock quantities persistently on-device.


## App Overview & Core Features


- **Inventory & Materials Management (Room CRUD):** Create, view, update, and delete finished jewellery pieces (with stock quantities) and linked materials, persisted locally across app restarts.
- **Navigation & Material 3 UI:** using Jetpack Compose Navigation (`NavHost` / `NavController`), supporting portrait/landscape layouts and light/dark themes.
- **State Management:** `ViewModel` and `StateFlow` for UI state across recomposition and rotation.
- **CameraX Integration:** In-app camera preview, photo capture, and image display for finished jewellery items (with runtime permission handling).

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3, Navigation Compose
- **Persistence:** Room (Entities, DAOs, Database)
- **Background Work:** WorkManager
- **Hardware / Media:** CameraX, Android Sensor Framework
- **Architecture:** MVVM (`ViewModel` + `StateFlow`)

## How to Build and Run

### Requirements
- Android Studio
- Android SDK
- Physical Android device or Android Emulator (android API 30)

### Steps
1. Clone the repository:
   ```bash
   git clone https://github.com/valerkahere/VelourossIMS.git
   ```
2. Open the `VelourossIMS` folder in **Android Studio**.
3. Wait for Gradle sync to finish (or build from the terminal with `./gradlew assembleDebug` / `gradlew.bat assembleDebug`).
4. Select an emulator or connected Android device and click **Run** (`app`).

## Running Tests

- **Unit tests:**
  ```bash
  ./gradlew test
  ```
- **Instrumented / UI tests (device or emulator required):**
  ```bash
  ./gradlew androidTest
  ```


## Project Structure

- `app/src/main/` — Application source code, Compose UI screens, Room database, ViewModels, CameraX/sensor logic, WorkManager worker, and resources
- `app/src/test/` — Local unit tests
- `app/src/androidTest/` — Instrumented / Compose UI tests
