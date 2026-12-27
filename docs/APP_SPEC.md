# CrewBid (`crew-bid`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #6 of 150 (Wave 1 · Position #6/30)
- **Package ID:** `com.northfield.crewbid`
- **Google Play Title (`<= 30` chars):** `CrewBid: Janitorial Bid Calc`
- **Cluster & Pillar:** `A3` — Mobile Field Services, Property Inspection, Cleaning & Specialty Technicians (Pillar A — Field Trade & Solo-Business Estimators/Inspectors)
- **Research Rubric Score:** **91/100**
- **Firebase Blaze Project:** `fleet-02-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `crew-bid-l89s6`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `crew-bid`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#crew-bid`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Room-by-room ISSA cleaning time & profitable commercial contract bids offline.
- **Competitor Gap Verified:** Google Play janitorial calculators (Cleaning Estimate Calculator, Cleaning Bid Pro) suffer from rigid formulas that ignore room-type density, fixture counts, and chemical/payroll burden, while commercial platforms like Swept and Lumiform charge $50-$120+/mo and bury fast walkthrough bidding behind enterprise onboarding.
- **Primary ASO Keyword:** `janitorial bid calculator`
- **Secondary ASO Keywords:** `cleaning estimate app`, `commercial cleaning quote`, `ISSA cleaning time calculator`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Split-Pane Room Tree & Live Labor Margin Ledger**
- **Design Archetype:** Swiss Utility
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F8FAFC` · Dark Surface: `#0F172A`
  - Primary Accent: `#0D9488` · Secondary Accent: `#F59E0B`
- **Typography Pairing:** Plus Jakarta Sans (Display/UI) + IBM Plex Mono (Sq-ft & labor hours tnum) (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Custom Compose Canvas stacked bar & margin-waterfall ledger that dynamically animates labor, payroll burden, supplies, and net profit as room frequencies change.
- **Native Android Superpower:** Jetpack Glance Home Screen Widget showing active monthly contract pipeline total, average gross margin %, and 1-tap New Walkthrough shortcut.
- **Permissions Policy:** None (zero sensitive runtime permissions; use zero-permission Android Photo Picker where image import is needed)

## 3. Core Pure-Kotlin Domain Engine
ISSA 612 cleaning-time production engine calculating minutes per room from floor type (VCT, carpet, tile, hardwood), fixture density (toilets, urinals, sinks, desks, glass doors), cleanable sq-ft, frequency multiplier (1x-7x/week), payroll burden + supply % + target gross margin to output monthly contract price, crew hours/night, and supply budget.

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- Offline room-by-room janitorial time & monthly contract bid calculator using ISSA production benchmarks
- Custom labor wage, payroll tax burden, chemical supply %, and target margin sliders
- Built-in office, medical, school, and retail room presets with fixture-count multipliers
- Instant plain-text & CSV scope-of-work breakdown export with zero account required

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`crewbid_pro_monthly`): `$5.99/mo`
  - Annual Subscription (`crewbid_pro_yearly`): `$39.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`crewbid_pro_lifetime`): `$69.99`
- **Pro Features:**
- Firebase AI Logic (gemini-2.5-flash) walkthrough note & photo-to-room-scope JSON generator
- Firebase Auth & Named Cloud Firestore sync for multi-estimator commercial walkthrough teams
- Branded commercial cleaning proposal PDF with room-by-room frequency matrix and signature block
- Custom company ISSA production-rate overrides, multi-shift crew planner, and bid win/loss margin analytics
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Walkthrough voice/note-to-scope structured JSON builder via Firebase AI Logic (gemini-2.5-flash): converts pasted walkthrough notes or selected facility photos into room-by-room square-footage estimates, fixture counts, and tailored nightly/weekly task checklists.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`facility_bids`, `room_templates`, `issa_rate_profiles`, `supply_cost_tables`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `backend-resilience`
- `android-qa-testing`
- `android-release-aso`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-add-building-rooms-and-fixtures.yaml`
- `.maestro/02-adjust-frequency-and-margin-ledger.yaml`
- `.maestro/03-export-scope-csv-and-pro-switcher.yaml`
