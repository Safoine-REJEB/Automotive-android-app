<div align="center">

# My CAR — Automotive Android Application

**A smartphone-based automotive control prototype using Android, MQTT, and embedded boards.**

![Android](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Language-Java-orange?logo=openjdk&logoColor=white)
![MQTT](https://img.shields.io/badge/Protocol-MQTT%205-660066)
![Project](https://img.shields.io/badge/Type-Academic%20Prototype-blue)

</div>

---

## Overview

**My CAR** is an academic Android project developed at **Deggendorf Institute of Technology (THD)**. It explores how a mobile application can provide an interface for vehicle-related functions and exchange commands and status information with embedded hardware through an MQTT broker.

The Android application is built in **Java** and is organized around separate Activities for the different functions. The system concept presented for the project connects the Android app and embedded boards through a **HiveMQ MQTT broker**, with a **TI CC3200** and an **ESP32** on the hardware side.

> This repository documents an educational prototype. It is not a production automotive system and must not be connected to safety-critical vehicle functions.

## Application Preview

### Main menu

<p align="center">
  <img src="docs/images/main-menu.png" alt="My CAR Android application main menu" width="260" />
</p>

### Implemented screens

| Function | Preview | Description |
|---|---|---|
| Light control | <img src="docs/images/light-control.png" alt="Light control screen" width="150" /> | Android screen for switching the light state. In the current `LightControl.java` implementation, the toggle updates the UI; no MQTT client logic is present in that Activity. |
| Lock / unlock | <img src="docs/images/lock-control.png" alt="Lock control screen" width="150" /> | Sends lock/unlock commands over MQTT and listens for status messages. |
| Locate vehicle | <img src="docs/images/locate-car.png" alt="Locate car screen" width="150" /> | Publishes a locate command intended to trigger the vehicle's light/beeping signals. |
| Climate / fan control | <img src="docs/images/climate-control.png" alt="Climate control screen" width="150" /> | Uses a slider to publish the fan-speed setting over MQTT. |
| Park Assist | <img src="docs/images/park-assist.png" alt="Park Assist screen" width="150" /> | Displays parking phases received over MQTT (`P1` to `P4`). |

*Screenshots are extracted from the project presentation delivered on 1 July 2026.*

## System Architecture

The system concept uses MQTT as the communication layer between the mobile application and the embedded boards.

<p align="center">
  <img src="docs/images/mqtt-architecture.png" alt="Android application, HiveMQ broker, CC3200 and ESP32 architecture" width="850" />
</p>

At a high level:

1. The Android application publishes commands or subscribes to status topics.
2. The MQTT broker routes messages between the application and the connected embedded nodes.
3. The CC3200 and ESP32 boards handle the board-side functions described in the project presentation.

## Features and MQTT Topics

The following topic names and message flows are visible in the Android source code:

| Function | Topic | App message flow |
|---|---|---|
| Lock / unlock | `car/lock/cmd` | Publishes `LOCK` or `UNLOCK` |
| Lock status | `car/lock/status` | Subscribes to status such as `LOCKED` and `UNLOCKED` |
| Locate vehicle | `car/locate/cmd` | Publishes `LOCATE` |
| Fan speed | `car/fan/speed` | Publishes the selected speed value |
| Parking status | `parking/phase` | Subscribes to parking phase updates (`P1`–`P4`) |

The board firmware must implement matching topics and payloads for end-to-end communication. The light-control screen is currently a UI implementation and should not be described as hardware-integrated unless its board communication is added or documented separately.

## Technology Stack

- **Android application:** Java, Android SDK, Android Activities and XML layouts
- **Build system:** Gradle (Kotlin DSL)
- **Messaging:** HiveMQ MQTT Client, MQTT 5
- **Embedded platforms in the system design:** ESP32 and Texas Instruments CC3200

The Android Gradle configuration currently declares both HiveMQ and Eclipse Paho MQTT dependencies. The inspected MQTT Activities use the HiveMQ client; check whether Paho is used elsewhere before removing its dependencies.

## Getting Started

### Requirements

- Android Studio
- Android SDK components requested by the Gradle project
- An Android device or emulator (the project currently sets `minSdk` to 26)
- For hardware testing: the compatible ESP32 / CC3200 firmware and an MQTT broker configured with the same topics and payloads

### Build the Android application

1. Clone the repository:

   ```bash
   git clone https://github.com/Safoine-REJEB/Automotive-android-app.git
   ```

2. Open the cloned project in Android Studio.
3. Allow Gradle to sync and install any missing SDK components requested by the project.
4. Build the debug APK from the project root:

   **Windows**

   ```bat
   gradlew.bat assembleDebug
   ```

   **macOS / Linux**

   ```bash
   ./gradlew assembleDebug
   ```

5. Install and run the application on an Android device or emulator.

> Hardware-connected functionality requires the board-side firmware to be running and configured to use the same MQTT broker, topics, and payload formats as the Android application.

## MQTT Configuration and Security Notice

The inspected Android Activities currently use the public broker host `broker.hivemq.com` on port `1883`. Broker settings and topic names are hard-coded in several Activities.

This is suitable only for a classroom/demo setup. A public broker and an unencrypted MQTT connection are not appropriate for vehicle control or private data. For a safer test deployment, use a private broker, authentication, TLS, unique project-specific topic prefixes, and externalized configuration. Never use this prototype to operate a real vehicle.

## Repository Structure

```text
Automotive-android-app/
├── app/                       # Android application source and resources
├── Boards Side/               # Existing board-side project folder
├── gradle/                    # Gradle wrapper configuration
├── build.gradle.kts
├── settings.gradle.kts
├── gradlew
├── gradlew.bat
├── .gitignore                 # Add/maintain this file
├── README.md
└── docs/
    └── images/                # Screenshots and architecture diagram
```

If `Boards Side` contains the firmware for both boards, consider reorganizing it into clearly named subfolders such as `firmware/cc3200/` and `firmware/esp32/`, then document each board's toolchain, wiring, pin assignments, and flashing steps. Keep the actual source folders intact when moving them.

## Suggested Next Improvements

- Add a short demonstration video or GIF showing the app communicating with the physical boards.
- Document the wiring, pin assignments, firmware build process, and board setup.
- Move MQTT connection handling and broker configuration into a reusable component rather than duplicating it across Activities.
- Move broker credentials and environment-specific settings out of source code.
- Add tests for MQTT payload handling and UI state updates.
- Clarify which controls are fully connected to hardware; in particular, complete or clearly label the light-control integration.

## Project Information

- **Institution:** Deggendorf Institute of Technology (THD)
- **Presentation date:** 1 July 2026
- **Supervisor:** Prof. Dr.-Ing. Götz Winterfeldt
- **Author:** Safoine Rejeb

---

*This README describes the Android source and the architecture shown in the accompanying project presentation. Hardware behavior should be verified against the current board firmware before relying on it.*
