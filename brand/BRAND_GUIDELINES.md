# Takt — Brand Identity & Design System

> **takt** *(noun, 1 syllable · /tɑːkt/)* — Beat, steady rhythm, tempo, cadence.  
> Built for quiet, everyday walking with hardware-precision accuracy and zero noise.

---

## 1. Logo System & Geometry

The **Takt Mark** consists of **three pure geometric primitives** sharing one modular stroke diameter (`d = 132` on a `1024 × 1024` master grid, horizontal gap `46`, vertical rise `124`):

1. **Grounded Step Pillar** *(left, neutral)* — the planted foot and steady daily baseline.
2. **Advancing Step Pillar** *(center, Pulse Coral)* — upward momentum and the next step forward.
3. **Cadence Beat Dot** *(right, locked to baseline)* — steady rhythmic pulse completing the asymmetric balance.

- **No shoes, stick figures, gradients, or fine lines.**
- **Uniform 1:1 optical stroke width** across all elements so the mark stays crisp from `1024px` store artwork down to `24px` status icons.
- **Clear space:** Maintain at least `0.5 × d` padding around the outer bounding box on all sides.
- **Minimum size:** `20dp` / `20px` (symbol only); `88dp` / `160px` width (horizontal wordmark lockup).

### Assets Provided

| File | Purpose | Spec |
|---|---|---|
| `takt_icon_master_1024.png` | Google Play Store / master dark icon | 1024×1024 rounded-square PNG |
| `takt_icon_light_1024.png` | Light-theme icon variant | 1024×1024 rounded-square PNG |
| `takt_logo_symbol_dark.png` | Mark for dark surfaces | 1024×1024 transparent PNG |
| `takt_logo_symbol_light.png` | Mark for light surfaces | 1024×1024 transparent PNG |
| `takt_logo_mono_white.png` | Monochrome white mark | 1024×1024 transparent PNG |
| `takt_logo_mono_dark.png` | Monochrome obsidian mark | 1024×1024 transparent PNG |
| `takt_adaptive_foreground_1024.png` | Adaptive icon foreground (safe-zone padded) | 1024×1024 transparent PNG |
| `takt_adaptive_background_1024.png` | Adaptive icon background (radial obsidian) | 1024×1024 PNG |
| `takt_splash_logo_512.png` | Android 12+ splash icon | 512×512 transparent PNG |
| `takt_wordmark_dark.png` / `_light.png` | Horizontal lockups | 1400×420 transparent PNG |
| `svg/*.svg` | Master vector originals | Clean geometric SVG |
| `preview_sheet.png` | Visual board (masks, sizes, palette) | 1920×1280 PNG |

---

## 2. Color System

### Brand Accents
| Token | Dark Mode | Light Mode | Usage |
|---|---|---|---|
| **Pulse Coral** | `#FF5A36` | `#E44825` | Active progress arc, center logo pillar, primary CTA |
| **Pulse Coral Soft** | `#2D1914` | `#FDECE8` | Subtle accent pill / permission card container |
| **Emerald Complete** | `#32C779` | `#1D9858` | Goal-reached ring, calendar hits, streak badge |

### Neutral Surfaces
| Token | Dark (OLED Default) | Light (Alabaster) |
|---|---|---|
| **Background** | `#0B0B0D` (Obsidian) | `#F6F6F2` (Alabaster) |
| **Surface (Card)** | `#141418` | `#FFFFFF` |
| **Elevated Surface** | `#1C1C22` | `#ECECE6` |
| **Hairline Border** | `#272730` | `#E0E0D8` |
| **Primary Ink** | `#F4F4F1` | `#121215` |
| **Muted Ink** | `#8E8E99` | `#666670` |

> **Accessibility:** `#F4F4F1` on `#0B0B0D` exceeds **18:1** contrast; `#FF5A36` on `#0B0B0D` achieves **6.1:1** contrast; `#121215` on `#FFFFFF` exceeds **18:1** contrast.

---

## 3. Typography & Wordmark

- **Wordmark:** Lowercase **`takt`**, geometric bold sans-serif (`Inter` / `Segoe UI` / system sans-serif), tracking **`-0.04em`**.
- **UI Type Scale:**
  - Hero counter (`Display Large`): `54sp` SemiBold, `-2.0sp` tracking, **tabular numerals (`tnum`)**.
  - Section headers (`Headline Large`): `28sp` SemiBold, `-0.6sp` tracking.
  - Eyebrow labels (`Label Medium`): `11sp` Medium, uppercase, `+1.2sp` tracking.
  - All counters, metrics, dates, and chart labels enable `fontFeatureSettings = "tnum"` to eliminate jitter during live step animation.

---

## 4. Android Launcher Icon & Splash Screen

- **Adaptive icon canvas:** `108 × 108 dp` vector XML ([ic_launcher_foreground.xml](../app/src/main/res/drawable/ic_launcher_foreground.xml), [ic_launcher_background.xml](../app/src/main/res/drawable/ic_launcher_background.xml), [ic_launcher_monochrome.xml](../app/src/main/res/drawable/ic_launcher_monochrome.xml)).
- **Safe zone compliance:** All logo geometry occupies `x ∈ [31.35, 76.65]`, `y ∈ [30.80, 77.20]` — strictly centered inside the `66 × 66 dp` Android safe mask, ensuring crisp framing on:
  - **Redmi / Xiaomi HyperOS** squircle icons
  - **Google Pixel** circular icons & Android 13+ monochrome themed icons
  - **Samsung One UI** rounded-square icons
- **Splash screen (Android 12+):** Native zero-flash `windowSplashScreenBackground` (`#0B0B0D` dark / `#F6F6F2` light) paired with `ic_splash_logo.xml` / `ic_splash_logo_light.xml` ([values-v31/themes.xml](../app/src/main/res/values-v31/themes.xml), [values-night-v31/themes.xml](../app/src/main/res/values-night-v31/themes.xml)).

---

## 5. Android Integration Notes

Already integrated directly into this project:
1. `app/src/main/res/values/strings.xml` → `app_name = "Takt"`
2. `app/src/main/res/drawable/ic_launcher_background.xml` → radial obsidian gradient
3. `app/src/main/res/drawable/ic_launcher_foreground.xml` → Takt 3-module vector mark
4. `app/src/main/res/drawable/ic_launcher_monochrome.xml` → themed icon layer
5. `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` & `ic_launcher_round.xml`
6. `app/src/main/res/drawable/ic_splash_logo.xml` & `ic_splash_logo_light.xml`
7. `app/src/main/res/values-v31/themes.xml` & `values-night-v31/themes.xml`

For Google Play Store submission, upload `brand/takt_icon_master_1024.png` as the store listing icon and rename `applicationId` in `app/build.gradle.kts` (e.g., to `com.takt.steps` or your own reverse-domain ID).
