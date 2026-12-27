# Privacy Policy — CrewBid (`com.northfield.crewbid`)

**Effective Date:** December 27, 2026
**Developer:** Northfield Software LTD (Maani Singh), 89 Queens Head Road, Birmingham, UK
**Support & Privacy Contact:** maanindersinghsidhu@gmail.com
**Hosted Policy URL:** https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crew-bid

## 1. Offline-First Architecture & Local Data
CrewBid is engineered as an offline-first commercial janitorial estimator. Building bids, room square footage, fixture counts, ISSA 612 cleaning times, wage/burden rates, and margin calculations are stored locally on your device in an encrypted-at-rest Android Room database and Jetpack DataStore preferences.

- **Zero Ads & Zero Ad-Tracking SDKs:** CrewBid contains no advertising SDKs, no third-party behavioral analytics, and no cross-app tracking.
- **Zero Sensitive Device Permissions:** CrewBid requests zero dangerous runtime permissions (no camera, location, contacts, or microphone permissions). Facility photos are selected strictly via the privacy-preserving Android Photo Picker (`PickVisualMedia`).

## 2. Optional Cloud Features (CrewBid Pro)
All core calculator, room tree, margin ledger, and plain-text/CSV export features work 100% offline with no account required. If you choose to subscribe to **CrewBid Pro** and enable optional cloud capabilities:

- **Google Play Billing:** Subscriptions (`crewbid_pro_monthly`, `crewbid_pro_yearly`) and lifetime unlocks (`crewbid_pro_lifetime`) are processed securely by Google Play. CrewBid never receives or stores your payment card details.
- **Optional Google Sign-In & Cloud Firestore Sync:** Signing in via Android Credential Manager authenticates your estimator account within an isolated Identity Platform tenant (`crew-bid-l89s6`) and syncs your bid records under `/users/{uid}/` in Cloud Firestore (`crew-bid` database on `fleet-02-maani`).
- **Gemini AI Walkthrough-to-Scope (`gemini-2.5-flash`):** When you invoke the AI Walkthrough Builder online, your pasted walkthrough notes or selected facility photo are transmitted via Firebase AI Logic strictly to generate the requested room-by-room cleaning scope JSON and are not sold or used for advertising.

## 3. Data Export, Retention & Deletion
You retain full ownership of your bids. You can export your portfolio at any time as CSV, plain text, JSON backup, or branded PDF proposals, or delete individual building bids and sign out of optional cloud sync in Settings. To request deletion of cloud-synced records, email maanindersinghsidhu@gmail.com.
