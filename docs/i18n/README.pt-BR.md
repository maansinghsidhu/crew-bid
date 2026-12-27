# CrewBid — Aplicativo Android de Gerenciamento e Licitação de Tripulação

**Package ID:** `com.northfield.crewbid`  
**License:** Apache-2.0  
**Platform:** Android 8.0+ (API 26–35), Jetpack Compose, Material 3, Room, Kotlin Coroutines & Flow.

---

## Overview

**CrewBid** is a high-precision, offline-first commercial cleaning bid calculator and payroll margin waterfall engine designed specifically for janitorial contractors, facility service owners, and independent cleaning professionals. By leveraging industry-standard **ISSA 612 cleaning production rates**, CrewBid eliminates guesswork, accounts for payroll burdens and operational overhead, and safeguards profit margins on every single contract.

---

## Core ISSA 612 Features

1. **Room-by-Room Cleaning Time Engine:**
   - Accurate production rate calculations across restrooms, private offices, open cubicles, corridors, lobbies, and hard-surface floors.
   - Adjusts for cleaning frequencies (1x to 7x weekly) and specialized floor care tasks (strip & wax, auto-scrubbing, carpet extraction).
2. **Payroll Burden & Margin Waterfall Ledger:**
   - Instant calculation of gross labor hours vs. burdened labor costs including FICA, FUTA, SUTA, workers' compensation, cleaning supplies overhead, supervisor load, and target net profit margins.
3. **Offline-First Room Persistence:**
   - Local SQLite / Room database ensures estimators can calculate bids directly on job sites without cellular or Wi-Fi coverage.
4. **Instant Export & Sharing:**
   - One-tap export of professional bid summaries and cleaning specs to CSV, plain text, or clipboard sharing.

---

## Free vs. Pro Tier Architecture

- **AppTier.FREE (Open Source / FOSS & Play Base):**
  - Fully functional offline ISSA 612 calculator, room database, margin ledger, and TXT/CSV export. Zero ads, zero tracking, zero mandatory sign-up wall.
- **CrewBid Pro (Optional Cloud Upgrade):**
  - Powered by Play Billing v8 / EntitlementRepository.
  - **Gemini 2.5 Flash AI Walkthrough Builder:** Dictate or type site walkthrough notes and automatically structure room inventories and estimated cleaning minutes.
  - **Branded PDF Proposals:** Generate polished, professional PDF client proposals complete with company branding, scope of work, and professional terms.
  - **Encrypted Team Sync:** Optional multi-device team sync via Firebase Identity Platform (Google OAuth / email) and named Firestore collections.

---

## Privacy Guarantee

- **Zero Ads, Zero Trackers:** CrewBid contains no third-party ad networks, analytics SDKs, or invasive data harvesters.
- **Local Data Sovereign:** All bid calculations and room inventories remain strictly on your device unless you explicitly opt in to CrewBid Pro cloud sync.

---

## Build & Test Instructions

Prerequisites: JDK 17, Android SDK (compileSdk/targetSdk 35).

### Run Unit & Robolectric Tests
```bash
./gradlew testDebugUnitTest
```

### Assemble Release APK / AAB
```bash
./gradlew assembleRelease
```

---

## License

Copyright © 2026 Northfield Software LTD. Licensed under the [Apache-2.0 License](LICENSE).