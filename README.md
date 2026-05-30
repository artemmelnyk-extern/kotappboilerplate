# Kotlin Android BLE Boilerplate

A minimal, ready-to-build Android project in Kotlin with Bluetooth Low Energy (BLE) scaffolding, ViewBinding, and GitHub Actions CI.

---

## Project description

| Attribute       | Value                                      |
|-----------------|--------------------------------------------|
| Language        | Kotlin 1.9.25                              |
| Min SDK         | 26 (Android 8.0)                           |
| Target/Compile SDK | 35                                      |
| Gradle          | 8.9                                        |
| AGP             | 8.4.0                                      |
| JVM target      | 17                                         |
| Build feature   | ViewBinding                                |

The app scans for a BLE peripheral advertising a specific **Service UUID**, connects, enables notifications on a **Characteristic UUID**, and displays incoming data. Both UUIDs are defined as constants at the top of `MainActivity.kt` — replace them with your peripheral's actual values.

---

## Project structure

```
Boilerplate/
├── .github/
│   └── workflows/
│       └── build.yml          ← CI: build APK + lint on every push/PR
├── app/
│   ├── build.gradle           ← Module-level dependencies & build config
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/boilerplate/
│       │   └── MainActivity.kt  ← BLE scan → connect → notify scaffold
│       └── res/
│           ├── layout/activity_main.xml
│           └── values/strings.xml
├── build.gradle               ← Root: plugin version declarations only
├── gradle.properties          ← JVM args, AndroidX, config-cache
├── settings.gradle            ← Repositories + module include
├── gradlew / gradlew.bat      ← Gradle wrapper scripts
└── gradle/wrapper/
    └── gradle-wrapper.properties  ← Points to Gradle 8.9
```

---

## First-time setup (local)

### Prerequisites
- JDK 17 (`java -version` should show `17.x`)
- Android SDK with platform `35` and build-tools `35.x`

### 1 — Generate the Gradle wrapper JAR

The `gradlew` script requires `gradle/wrapper/gradle-wrapper.jar` which is a binary file and is **not** included in this template.
Generate it once after cloning:

```bash
# If Gradle CLI is installed globally:
gradle wrapper --gradle-version 8.9

# Alternatively, copy gradle-wrapper.jar from another Android project:
cp /path/to/other-project/gradle/wrapper/gradle-wrapper.jar \
   gradle/wrapper/gradle-wrapper.jar
```

### 2 — Build a Debug APK

```bash
chmod +x gradlew          # Linux / macOS only
./gradlew assembleDebug
```

The APK is output to `app/build/outputs/apk/debug/app-debug.apk`.

### 3 — Install on a connected device

```bash
./gradlew installDebug
```

### 4 — Run lint

```bash
./gradlew lintDebug
# Report: app/build/reports/lint-results-debug.html
```

---

## GitHub Actions CI

The workflow at [.github/workflows/build.yml](.github/workflows/build.yml) runs automatically on every push and pull-request to `main`.

| Job    | What it does                              | Artifact                              |
|--------|-------------------------------------------|---------------------------------------|
| `build`| Compiles and assembles the Debug APK      | `debug-apk` (kept 7 days)             |
| `lint` | Runs Android Lint checks                  | `lint-report` (kept 7 days)           |

**No secrets or signing config needed** — the workflow only builds a debug APK.

---

## Customising the boilerplate

| What to change                        | Where                                  |
|---------------------------------------|----------------------------------------|
| App name                              | `app/src/main/res/values/strings.xml`  |
| Package / applicationId               | `app/build.gradle` + rename Java dirs  |
| BLE Service UUID                      | `MainActivity.kt` → `SERVICE_UUID`     |
| BLE Characteristic UUID               | `MainActivity.kt` → `CHAR_UUID`        |
| Data parsing logic                    | `MainActivity.kt` → `onNewData()`      |
| Button action                         | `MainActivity.kt` → `onActionClick()`  |
| UI layout                             | `res/layout/activity_main.xml`         |
| Target/min SDK versions               | `app/build.gradle`                     |
