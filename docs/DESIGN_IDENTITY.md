# CrewBid — Design Identity & Visual System

## 1. Brand Essence & Archetype
- **App Name:** CrewBid (`com.northfield.crewbid`)
- **Play Title:** `CrewBid: Janitorial Bid Calc`
- **Archetype:** **Swiss Utility** — crisp 8dp architectural grid, high-contrast slate and laboratory-white surfaces, razor-sharp hairline dividers (`1.dp`), tabular monospace metrics (`tnum`), and zero visual fluff. Built for commercial cleaning estimators walking active buildings under bright fluorescents or dim mechanical corridors.

## 2. Verified Color System (`>= 4.5:1` WCAG AA Contrast)
- **Material You Dynamic Color:** Supported as an optional toggle in Settings (default `false` so CrewBid's Swiss Utility teal/amber financial ledger identity is unmistakable on first launch and screenshots).

### Light Palette
| Token | Hex | Paired Ink | Contrast | Usage |
|---|---|---|---|---|
| `Background` / `Surface` | `#F8FAFC` | `#0F172A` | 17.4:1 | Primary Swiss canvas |
| `SurfaceContainerLow` | `#FFFFFF` | `#0F172A` | 18.0:1 | Ledger cards, room rows |
| `SurfaceContainerHigh` | `#E2E8F0` | `#0F172A` | 13.7:1 | Segmented switch tracks, headers |
| `Primary` | `#0F766E` | `#FFFFFF` | 5.47:1 | Primary CTAs, active tabs, labor bar |
| `PrimaryAccentBrand` | `#0D9488` | `#0F172A` | 4.86:1 | Signature chart highlights |
| `PrimaryContainer` | `#CCFBF1` | `#115E59` | 7.21:1 | Active frequency chips, selected room |
| `Secondary` | `#B45309` | `#FFFFFF` | 5.02:1 | Margin alerts, supply cost markers |
| `SecondaryAccentBrand` | `#F59E0B` | `#0F172A` | 9.52:1 | Margin waterfall profit highlight |
| `SecondaryContainer` | `#FEF3C7` | `#78350F` | 9.42:1 | Pro Best-Value badge, burden chip |
| `Outline` | `#CBD5E1` | — | — | Crisp 1dp architectural dividers |
| `Error` | `#B91C1C` | `#FFFFFF` | 6.47:1 | Destructive actions, negative margin |

### Dark Palette
| Token | Hex | Paired Ink | Contrast | Usage |
|---|---|---|---|---|
| `Background` / `Surface` | `#0F172A` | `#F8FAFC` | 17.4:1 | Night walkthrough slate surface |
| `SurfaceContainerLow` | `#1E293B` | `#F8FAFC` | 13.1:1 | Room cards, ledger panels |
| `SurfaceContainerHigh` | `#334155` | `#F8FAFC` | 9.15:1 | Elevated sheets, input wells |
| `Primary` | `#2DD4BF` | `#042F2E` | 10.6:1 | Primary CTAs, chart labor segment |
| `PrimaryContainer` | `#115E59` | `#CCFBF1` | 7.21:1 | Active chips, selected split pane |
| `Secondary` | `#FBBF24` | `#0F172A` | 11.4:1 | Profit/supply accents, Pro badge |
| `SecondaryContainer` | `#78350F` | `#FEF3C7` | 9.42:1 | Amber ledger highlight containers |
| `Outline` | `#334155` | — | — | Subtle 1dp slate borders |
| `Error` | `#F87171` | `#450A0A` | 6.22:1 | Margin deficit warning |

## 3. Typography Pairing
- **Display & UI Sans:** `Plus Jakarta Sans` (`res/font/plus_jakarta_sans.ttf`) — geometric clarity, tight tracking on `headlineMedium` / `titleLarge`, legible down to `labelMedium` at `150%` fontScale.
- **Numeric & Area Ledger Mono:** `IBM Plex Mono` (`res/font/ibm_plex_mono_regular.ttf`, `_medium.ttf`, `_semibold.ttf`) with `fontFeatureSettings = "tnum"` enforced on every square-footage, ISSA minute, labor hour, currency, and gross-margin readout so live sliders never cause horizontal jitter.

## 4. Bespoke UX Navigation: Split-Pane Room Tree & Live Labor Margin Ledger
- **Compact Phones (`< 600.dp`):** Top workspace mode selector (`Room Tree` | `Margin Ledger` | `AI Scope`) paired with a persistent **Live Bid Strip** pinned above the inset-safe footer showing monthly contract price, crew hours/night, and gross margin %. An interactive mini-waterfall bar stays visible inside the Room Tree header so every fixture or frequency tap animates the ledger immediately.
- **Expanded / Landscape / Tablet (`>= 600.dp`):** True two-pane architectural split (`42%` left Room Tree with floor-type badges, fixture counts, and `1x..7x/wk` frequency steppers; `58%` right Live Labor Margin Ledger with the full interactive `Canvas` waterfall, wage/burden/supply/margin sliders, and multi-shift crew breakdown).

## 5. Signature Custom Compose `Canvas` Control
- **`MarginWaterfallCanvas`:** Custom `Canvas` stacked bar and margin-waterfall ledger drawing 4 animated spring-interpolated cost/profit tiers (`Direct Labor`, `Payroll Burden`, `Chemical & Supplies`, `Net Gross Profit`) summing to the `Monthly Contract Price`. Users can tap any waterfall segment to inspect exact dollar & percentage breakdown with subtle `HapticFeedbackType.TextHandleMove` feedback, and watch bars re-proportion smoothly in real time as room cleaning frequencies (`1x–7x/week`) or margins change.

## 6. Native Android Superpower
- **Jetpack Glance Home Screen Widget (`CrewBidGlanceWidget`):** Resizable material-styled widget displaying active monthly contract pipeline total, weighted average gross margin %, active bid count, and a 1-tap `New Walkthrough` deep link (`crewbid://new-walkthrough`) directly into CrewBid's room builder.
- **Static App Shortcuts (`shortcuts.xml`):** Long-press launcher shortcuts for `New Walkthrough` and `Margin Ledger`.

## 7. Accessibility, Edge-to-Edge & 150% Font Scale Guarantees
- `enableEdgeToEdge()` with explicit `WindowInsets.safeDrawing` / `navigationBarsPadding()` / `imePadding()`.
- Minimum `48.dp` touch targets on all icon buttons, steppers, and tree nodes; non-color text/icon pairing on all margin health indicators.
- Tested under `fontScale = 1.5f` with `FlowRow` / `weight(1f)` wrapping and zero `maxLines = 1` clipping on primary labels.
