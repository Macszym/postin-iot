# PostIn — Smart Mailbox IoT System

End-to-end IoT system for a smart mailbox: ESP32 firmware talks via MQTT through a Python bridge to a Firebase backend, which feeds a React + TypeScript web dashboard and a Kotlin Android app. Built as a course project at AGH.

## What it does

- Detects when mail is delivered (VL53L7CX time-of-flight distance sensor)
- Logs temperature and humidity inside the mailbox (AHT20 sensor)
- Monitors battery voltage and warns when low
- Pushes real-time events to a web dashboard and the mobile app
- Sends Android push notifications on delivery / collection / low battery
- Allows remote control (LED, sensor poll interval) from the dashboard and app
- Tracks event history (delivery, emptied, paired, errors) in Firestore

## Architecture

```
       ┌──────────────────────────┐
       │   ESP32 (firmware/)      │
       │   • VL53L7CX (distance)  │
       │   • AHT20 (temp/humid)   │
       │   • Battery monitor      │
       └────────────┬─────────────┘
                    │  MQTT (Wi-Fi)
                    ▼
       ┌──────────────────────────┐
       │ Python bridge            │
       │ (bridge_aws_firebase/)   │
       │ MQTT ↔ Firestore         │
       └────────────┬─────────────┘
                    │  Firebase Admin SDK
                    ▼
       ┌──────────────────────────┐
       │  Firebase (Firestore +   │
       │  Cloud Functions + FCM)  │
       └────────┬──────────┬──────┘
                │          │
                ▼          ▼
       ┌──────────────┐ ┌──────────────┐
       │ Web (web/)   │ │ Mobile       │
       │ React + TS   │ │ (mobile/)    │
       │ Tailwind +   │ │ Kotlin       │
       │ Radix UI     │ │ + Firebase   │
       └──────────────┘ └──────────────┘
```

## Components

### `firmware/` — ESP32 (C, ESP-IDF)
- Custom drivers for **AHT20** (I2C temperature/humidity) and **VL53L7CX** (8×8 zone time-of-flight)
- Modular: `main`, `sensor_manager`, `network_manager`
- MQTT client over Wi-Fi with provisioning, deep sleep for power saving

### `bridge_aws_firebase/` — Python MQTT ↔ Firestore bridge
- Subscribes to mailbox MQTT topics
- Bidirectional sync with Firestore (events one way, commands the other way)
- Uses `paho-mqtt` and `firebase-admin`

### `web/` — React + TypeScript dashboard
- Real-time status, history, charts
- Remote configuration (poll interval, LED behaviour)
- Auth via Firebase, Tailwind + Radix UI for styling

### `mobile/` — Android app (Kotlin)
- Push notifications via FCM (Cloud Functions enforces cooldowns)
- Mirrors the web dashboard's main views

### `mobile/functions/` — Firebase Cloud Functions (TypeScript)
- Event-history fan-out, notification de-duplication, command routing

## Hardware

- ESP32-S3 microcontroller
- VL53L7CX 8 × 8 zone ToF sensor (mail-delivery detection)
- AHT20 temperature / humidity sensor
- Li-ion battery with voltage divider for monitoring

## Setup

The system has four moving parts; running it end-to-end requires:

1. **Firmware** — flash with ESP-IDF, configure Wi-Fi & MQTT broker
2. **Bridge** — Python 3.10+, set up a Firebase service account, run `bridge.py`
3. **Web** — `npm install && npm run dev` in `web/`, supply Firebase config via `.env`
4. **Mobile** — open `mobile/` in Android Studio, place your own `google-services.json`, build

Sensitive credentials (`serviceAccountKey.json`, `.env` files, `google-services.json`) are **not** committed — each component has placeholders and `.gitignore` entries. Configure them yourself from your own Firebase project.

## Project status

Complete proof-of-concept — works end-to-end on the hardware it was built for. A production-grade version would still need certificate pinning on MQTT, offline resilience, sharper notification rate-limiting, and OTA firmware updates.
