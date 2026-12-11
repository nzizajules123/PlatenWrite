# Platen — 1930s Manual Typewriter & System-Wide Android Keyboard

**Platen** is a tactile, skeuomorphic 1930s manual portable typewriter writing studio and **system-wide Android keyboard (`InputMethodService`)** built with **Kotlin** and **Jetpack Compose** (`minSdk 26`, `targetSdk 35`).

Designed to look and feel like a real 1930s matte-black enamel typewriter resting on a dark mahogany desk—engineered to run smoothly with zero lag on **2 GB RAM** phones as well as **4 GB+ RAM** flagships.

---

## Download APK

> **Latest Release:** [Download `Platen-v1.0.0.apk`](https://github.com/nzizajules123/PlatenWrite/releases/latest/download/Platen-v1.0.0.apk) (Android 8.0 Oreo and above)

### Quick Install on Android
1. Download `Platen-v1.0.0.apk` on your Android phone and tap it to install (allow *"Install unknown apps"* if prompted).
2. Open **Platen** and tap **Open Keyboard Settings** → enable **Platen Typewriter**.
3. Tap **Choose Keyboard** → select **Platen Typewriter** to use it in WhatsApp, Messages, Notes, Email, and every other app.

---

## Key Features

### Skeuomorphic 1930s Aesthetic
- **Mahogany Desk & Cream Rag Paper:** Cached dark mahogany wood-grain background and textured rag-paper sheet with torn/deckled edges emerging from a metallic platen roller.
- **Brass-Rimmed Concave Keys:** Circular, concave, dark-faced keys with aged brass bezels, dual-color black/red ink ribbon, metallic ribbon spools, and a semi-circular basket of type-bars.
- **Stamped Ink Realism:** Bundled `Special Elite` & `Courier Prime` fonts with deterministic `±0.4dp` vertical micro-offset and `0.85–1.0` ink opacity variation per character.

### Mechanical Immersion
- **Zero-Lag Audio Engine (`SoundPool`):** Pre-loaded mechanical key strikes, spacebar, carriage return slide, margin bell ding (at character 45 of 50), and paper feed with randomized pitch (`0.95–1.05`). Respects Android Silent/Vibrate mode.
- **Tactile Haptics (`VibrationEffect`):** Uses `PRIMITIVE_CLICK` (`EFFECT_CLICK` fallback) for regular keys and `PRIMITIVE_THUD` (`EFFECT_HEAVY_CLICK` fallback) for Carriage Return.
- **Swinging Type-Bar Animation:** 70ms Compose `Canvas` animation of a metallic type-bar swinging up to strike the ribbon at the active cursor position.
- **Lamp Mode:** Focus spotlight (`Brush.radialGradient`) centered on the live cursor `(x, y)` that smoothly brightens back up after 2.5 seconds of inactivity.
- **Stamp Tray & Crimson Wax Seals:** Collapsible drawer to place draggable rubber stamps (*DRAFT*, *CONFIDENTIAL*, *URGENT*, dynamic *DATE*) and an embossed crimson wax seal.
- **Document Persistence & Export:** Local JSON storage (text + stamp coordinates) and one-tap **PDF** (`PdfDocument`), **PNG**, or **Copy Text** sharing.

### Daily-Driver System Keyboard (`InputMethodService`)
- Works system-wide in WhatsApp, Instagram, Notes, Gmail, and any text field.
- **Spacebar Cursor Swipe:** Slide left/right on the spacebar to move the cursor precisely.
- **Swipe-Left on Backspace (`⌫`):** Deletes whole words in one gesture.
- **Long-Press Accents & Punctuation:** Hold vowels, numbers, or punctuation for quick alternates (`á à â ä`, `ñ`, `? ! … —`).
- **Built-in Vintage Emoji Drawer (`☺`):** 4 categorized tabs styled in brass & dark enamel.
- **Auto-Capitalization, Double-Space Period & Adjustable Height:** Compact / Standard / Tall layouts.

### Engineered for 2 GB RAM & 4 GB+ RAM Androids
- **Automatic Hardware Tier (`PerformanceProfile`):** Detects device RAM (`ActivityManager.getMemoryInfo` + `isLowRamDevice`) and tunes audio sample rate (`22.05 kHz` / 6 streams on 2 GB phones vs `44.1 kHz` / 12 streams on 4 GB+), IME header complexity, and paper speckle count.
- **Zero-Allocation Rendering:** Uses `Modifier.drawWithCache` for desk, paper, and brass key shaders, and draws typed characters straight from a `CharArray` with zero per-keystroke `String` allocations.
- **OS Memory Cooperation:** `PlatenInputMethodService.onTrimMemory()` releases native audio buffers under memory pressure and reloads them lazily on demand.

---

## Project Structure

```text
PlatenWrite/
├── app/                          # Native Android app & IME (Kotlin + Jetpack Compose)
│   └── src/main/java/com/platen/app/
│       ├── data/                 # DocumentRepository, PlatenPrefs, DocumentExporter (PDF/PNG)
│       ├── engine/               # PerformanceProfile, TypewriterFeedback, SoundPool, Haptics
│       ├── ime/                  # PlatenInputMethodService (System-wide keyboard)
│       └── ui/                   # PlatenScreen, OnboardingScreen, paper/, keyboard/, theme/
├── web/                          # React + Tailwind CSS landing page & interactive web demo
└── .github/workflows/
    └── build-apk.yml             # Automated Android APK build & GitHub Release workflow
```

---

## Local Development

### Android App
Open the root folder in **Android Studio (Ladybug+)** with JDK 17 and Android SDK 35, then run on a device or build via:
```bash
./gradlew assembleRelease
```

### Web Landing Page & Interactive Demo (`web/`)
```bash
cd web
npm install
npm run dev
```
