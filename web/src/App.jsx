import React from 'react'
import {
  CheckCircle2,
  Cpu,
  Download,
  FileText,
  Flame,
  Github,
  Keyboard,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Stamp,
  Volume2,
} from 'lucide-react'
import InteractiveTypewriterDemo from './components/InteractiveTypewriterDemo'

const APK_DOWNLOAD_URL =
  'https://github.com/nzizajules123/PlatenWrite/releases/latest/download/Platen-v1.0.0.apk'
const GITHUB_REPO_URL = 'https://github.com/nzizajules123/PlatenWrite'

const FEATURES = [
  {
    icon: Flame,
    title: 'Curved Tracking Desk Lamp',
    desc: 'A Bézier-curved banker’s lamp beam arches from the top-left corner and bends smoothly to follow your live typing cursor, brightening after a 2.5s pause.',
  },
  {
    icon: Keyboard,
    title: 'System-Wide Android Keyboard',
    desc: 'Replaces your default phone keyboard across WhatsApp, Messages, Notes, Gmail, and every app via native InputMethodService.',
  },
  {
    icon: Volume2,
    title: 'Zero-Lag SoundPool Audio',
    desc: 'Pre-loaded mechanical key strikes with pitch randomization (0.95–1.05x), carriage return slide, and margin bell ding at char 45.',
  },
  {
    icon: Cpu,
    title: '2 GB & 4 GB+ RAM Optimized',
    desc: 'Auto-detects device RAM to scale audio sample rate (22 kHz / 44.1 kHz), cache Canvas shaders, and cooperate with Android onTrimMemory.',
  },
  {
    icon: Stamp,
    title: 'Draggable Stamps & Wax Seals',
    desc: 'Stamp DRAFT, CONFIDENTIAL, URGENT, dynamic DATE, and embossed crimson wax seals onto textured deckled rag paper.',
  },
  {
    icon: FileText,
    title: 'PDF & PNG Sheet Export',
    desc: 'Render your stamped typography, deckled paper texture, and wax seals into a shareable A4 PDF or crisp PNG in one tap.',
  },
]

const KEYBOARD_EXTRAS = [
  'Spacebar left/right cursor swipe',
  'Swipe-left on Backspace to delete whole words',
  'Long-press vowels & punctuation for accents (á, é, ñ, —, …)',
  'Built-in 4-category vintage Emoji drawer',
  'Auto-capitalization & double-space period',
  'Compact / Standard / Tall keyboard height modes',
]

export default function App() {
  return (
    <div className="min-h-screen flex flex-col">
      {/* Top Navigation */}
      <header className="sticky top-0 z-40 backdrop-blur-md bg-espresso-950/88 border-b border-brass-dark/45">
        <div className="max-w-6xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-full brass-rim p-[2px] shadow-md">
              <div className="w-full h-full rounded-full key-concave flex items-center justify-center font-typewriter text-brass-light text-lg">
                P
              </div>
            </div>
            <div>
              <span className="font-typewriter text-lg tracking-wider text-ivory-light">PLATEN</span>
              <span className="ml-2 hidden sm:inline-block text-[10px] font-mono uppercase tracking-widest px-2.5 py-0.5 rounded-full emerald-glass border border-emeraldLamp-300/40 text-brass-light">
                1930 · Android IME
              </span>
            </div>
          </div>

          <nav className="hidden md:flex items-center gap-6 text-xs font-mono tracking-wider text-ivory-muted">
            <a href="#demo" className="hover:text-brass-light transition">
              LIVE DEMO
            </a>
            <a href="#features" className="hover:text-brass-light transition">
              FEATURES
            </a>
            <a href="#performance" className="hover:text-brass-light transition">
              2GB–4GB+ RAM
            </a>
            <a href="#install" className="hover:text-brass-light transition">
              INSTALL GUIDE
            </a>
          </nav>

          <div className="flex items-center gap-2.5">
            <a
              href={GITHUB_REPO_URL}
              target="_blank"
              rel="noreferrer"
              className="p-2 rounded-lg border border-brass-dark/70 bg-espresso-900 text-ivory-muted hover:text-brass-light hover:border-brass-mid transition"
              aria-label="GitHub Repository"
            >
              <Github className="w-4 h-4" />
            </a>
            <a
              href={APK_DOWNLOAD_URL}
              className="inline-flex items-center gap-2 px-4 py-2 rounded-lg brass-rim text-enamel-deep font-mono font-bold text-xs tracking-wider shadow-lg hover:brightness-110 transition"
            >
              <Download className="w-4 h-4" />
              INSTALL APK
            </a>
          </div>
        </div>
      </header>

      {/* Hero + Live Interactive Demo */}
      <main className="flex-1">
        <section id="demo" className="max-w-6xl mx-auto px-4 sm:px-6 pt-12 pb-20 lg:pt-16">
          <div className="grid lg:grid-cols-12 gap-12 items-center">
            {/* Left Copy & Install CTA */}
            <div className="lg:col-span-6 space-y-6">
              <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full emerald-glass border border-emeraldLamp-300/40 text-xs font-mono text-ivory-light shadow-md">
                <Sparkles className="w-3.5 h-3.5 text-brass-light" />
                Android 8.0+ · Curved Lamp Mode · 2GB & 4GB+ RAM Ready
              </div>

              <h1 className="font-typewriter text-4xl sm:text-5xl lg:text-[54px] leading-[1.12] text-ivory-light">
                A 1930s Portable Typewriter for{' '}
                <span className="text-brass-bright">Every Android App.</span>
              </h1>

              <p className="font-mono text-sm sm:text-base leading-relaxed text-ivory-base/85 max-w-xl">
                <strong className="text-ivory-light">Platen</strong> replaces your glass phone keyboard with
                brass-rimmed mechanical keys, a curved banker’s lamp spotlight that tracks your typing, zero-lag clack
                acoustics, and a vintage writing studio—crafted to glide smoothly on{' '}
                <span className="text-emeraldLamp-300 font-bold">2 GB RAM</span> phones and{' '}
                <span className="text-brass-light font-bold">4 GB+</span> flagships.
              </p>

              {/* Primary Install & Demo Buttons */}
              <div className="flex flex-wrap items-center gap-3.5 pt-2">
                <a
                  href={APK_DOWNLOAD_URL}
                  className="inline-flex items-center gap-2.5 px-6 py-3.5 rounded-xl brass-rim text-enamel-deep font-mono font-bold text-sm tracking-wider shadow-[0_12px_32px_rgba(232,197,103,0.28)] hover:brightness-110 active:translate-y-0.5 transition"
                >
                  <Download className="w-5 h-5" />
                  DOWNLOAD APK (1.15 MB)
                </a>

                <a
                  href="#install"
                  className="inline-flex items-center gap-2 px-5 py-3.5 rounded-xl emerald-glass border border-emeraldLamp-300/45 text-ivory-light font-mono font-bold text-xs tracking-wider hover:brightness-115 transition"
                >
                  <Smartphone className="w-4 h-4 text-brass-light" />
                  HOW TO INSTALL
                </a>
              </div>

              {/* Trust / Compatibility Strip */}
              <div className="grid grid-cols-3 gap-3 pt-5 border-t border-brass-dark/45">
                <div className="p-3 rounded-xl bg-espresso-900/75 border border-brass-dark/40">
                  <div className="font-typewriter text-xl text-emeraldLamp-300">2GB+</div>
                  <div className="font-mono text-[11px] text-ivory-muted">RAM Auto Lite</div>
                </div>
                <div className="p-3 rounded-xl bg-espresso-900/75 border border-brass-dark/40">
                  <div className="font-typewriter text-xl text-brass-light">API 26–35</div>
                  <div className="font-mono text-[11px] text-ivory-muted">Android 8 to 15</div>
                </div>
                <div className="p-3 rounded-xl bg-espresso-900/75 border border-brass-dark/40">
                  <div className="font-typewriter text-xl text-brass-light">1.15 MB</div>
                  <div className="font-mono text-[11px] text-ivory-muted">Offline & Private</div>
                </div>
              </div>
            </div>

            {/* Right Interactive Live Phone Demo */}
            <div className="lg:col-span-6">
              <InteractiveTypewriterDemo />
            </div>
          </div>
        </section>

        {/* Features Grid */}
        <section id="features" className="py-20 bg-espresso-900/65 border-y border-brass-dark/40">
          <div className="max-w-6xl mx-auto px-4 sm:px-6">
            <div className="text-center max-w-2xl mx-auto mb-14">
              <p className="font-mono text-xs tracking-[0.25em] text-emeraldLamp-300 uppercase mb-2">
                Crafted Mechanism
              </p>
              <h2 className="font-typewriter text-3xl sm:text-4xl text-ivory-light">
                Every Keystroke Feels Physical
              </h2>
            </div>

            <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-6">
              {FEATURES.map(({ icon: Icon, title, desc }) => (
                <div
                  key={title}
                  className="p-6 rounded-2xl bg-espresso-950/90 border border-brass-dark/55 hover:border-brass-bright/70 transition shadow-xl"
                >
                  <div className="w-11 h-11 rounded-xl emerald-glass border border-emeraldLamp-300/40 flex items-center justify-center text-brass-light mb-4 shadow-inner">
                    <Icon className="w-5 h-5" />
                  </div>
                  <h3 className="font-typewriter text-lg text-ivory-light mb-2">{title}</h3>
                  <p className="font-mono text-xs leading-relaxed text-ivory-base/80">{desc}</p>
                </div>
              ))}
            </div>

            {/* Daily-driver keyboard strip */}
            <div className="mt-10 p-6 sm:p-8 rounded-2xl bg-gradient-to-r from-emeraldLamp-900/55 via-espresso-900/95 to-espresso-950 border border-emeraldLamp-500/40 shadow-xl">
              <h3 className="font-typewriter text-xl text-brass-light mb-4">
                Built to Replace Your Daily Phone Keyboard
              </h3>
              <div className="grid sm:grid-cols-2 lg:grid-cols-3 gap-3">
                {KEYBOARD_EXTRAS.map((item) => (
                  <div key={item} className="flex items-start gap-2.5 font-mono text-xs text-ivory-light/90">
                    <CheckCircle2 className="w-4 h-4 text-emeraldLamp-300 shrink-0 mt-0.5" />
                    <span>{item}</span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </section>

        {/* 2GB RAM vs 4GB+ RAM Performance Architecture */}
        <section id="performance" className="py-20 max-w-6xl mx-auto px-4 sm:px-6">
          <div className="text-center max-w-2xl mx-auto mb-12">
            <p className="font-mono text-xs tracking-[0.25em] text-brass-bright uppercase mb-2">
              Zero Lag Engineering
            </p>
            <h2 className="font-typewriter text-3xl sm:text-4xl text-ivory-light">
              Smooth on 2 GB RAM. Rich on 4 GB+ RAM.
            </h2>
          </div>

          <div className="grid md:grid-cols-2 gap-6">
            <div className="p-7 rounded-2xl bg-espresso-950/90 border border-emeraldLamp-500/55 shadow-xl">
              <div className="inline-block px-3 py-1 rounded-full emerald-glass border border-emeraldLamp-300/45 font-mono text-[11px] font-bold text-brass-light mb-4">
                AUTO LITE TIER · 2 GB RAM PHONES
              </div>
              <ul className="space-y-3 font-mono text-xs text-ivory-base/90">
                <li className="flex gap-2.5">
                  <ShieldCheck className="w-4 h-4 text-emeraldLamp-300 shrink-0" />
                  <span>22.05 kHz IME-only SoundPool subset (50% less audio RAM, instant load)</span>
                </li>
                <li className="flex gap-2.5">
                  <ShieldCheck className="w-4 h-4 text-emeraldLamp-300 shrink-0" />
                  <span>Pre-cached brass key & desk shaders via Compose drawWithCache</span>
                </li>
                <li className="flex gap-2.5">
                  <ShieldCheck className="w-4 h-4 text-emeraldLamp-300 shrink-0" />
                  <span>Zero-allocation CharArray text rendering prevents GC stutters</span>
                </li>
                <li className="flex gap-2.5">
                  <ShieldCheck className="w-4 h-4 text-emeraldLamp-300 shrink-0" />
                  <span>Slim IME header & onTrimMemory() buffer release so Android never kills it</span>
                </li>
              </ul>
            </div>

            <div className="p-7 rounded-2xl bg-espresso-950/90 border border-brass-mid/60 shadow-xl">
              <div className="inline-block px-3 py-1 rounded-full bg-brass-mid/20 border border-brass-bright/60 font-mono text-[11px] font-bold text-brass-light mb-4">
                BALANCED & FULL TIERS · 4 GB – 12 GB RAM
              </div>
              <ul className="space-y-3 font-mono text-xs text-ivory-base/90">
                <li className="flex gap-2.5">
                  <ShieldCheck className="w-4 h-4 text-brass-bright shrink-0" />
                  <span>Full 44.1 kHz 12-stream stereo mechanical audio engine</span>
                </li>
                <li className="flex gap-2.5">
                  <ShieldCheck className="w-4 h-4 text-brass-bright shrink-0" />
                  <span>70ms swinging metallic type-bar animation in both Studio and IME</span>
                </li>
                <li className="flex gap-2.5">
                  <ShieldCheck className="w-4 h-4 text-brass-bright shrink-0" />
                  <span>Curved Bézier desk lamp spotlight + high-density rag paper fibers</span>
                </li>
                <li className="flex gap-2.5">
                  <ShieldCheck className="w-4 h-4 text-brass-bright shrink-0" />
                  <span>Manual Performance Tier toggle in Settings (Auto / 2GB Lite / Full)</span>
                </li>
              </ul>
            </div>
          </div>
        </section>

        {/* 3-Step Install Guide */}
        <section id="install" className="py-20 bg-espresso-900/75 border-t border-brass-dark/45">
          <div className="max-w-4xl mx-auto px-4 sm:px-6 text-center">
            <p className="font-mono text-xs tracking-[0.25em] text-emeraldLamp-300 uppercase mb-2">
              Get Started in 60 Seconds
            </p>
            <h2 className="font-typewriter text-3xl sm:text-4xl text-ivory-light mb-10">
              Install Platen on Your Android
            </h2>

            <div className="grid md:grid-cols-3 gap-5 text-left mb-10">
              {[
                {
                  step: '01',
                  title: 'Download APK',
                  body: 'Tap the Download APK button to save Platen-v1.0.0.apk directly to your Android phone and tap to install.',
                },
                {
                  step: '02',
                  title: 'Enable Keyboard',
                  body: 'Open Platen, tap "Open Keyboard Settings", and toggle on Platen Typewriter in Android settings.',
                },
                {
                  step: '03',
                  title: 'Switch & Type',
                  body: 'Tap "Choose Keyboard" and pick Platen Typewriter to use it in WhatsApp, Notes, and every app.',
                },
              ].map((s) => (
                <div key={s.step} className="p-6 rounded-2xl bg-espresso-950/90 border border-brass-dark/60">
                  <div className="font-mono text-xs font-bold tracking-widest text-emeraldLamp-300 mb-2">
                    STEP {s.step}
                  </div>
                  <h3 className="font-typewriter text-lg text-ivory-light mb-2">{s.title}</h3>
                  <p className="font-mono text-xs leading-relaxed text-ivory-base/80">{s.body}</p>
                </div>
              ))}
            </div>

            <a
              href={APK_DOWNLOAD_URL}
              className="inline-flex items-center gap-2.5 px-8 py-4 rounded-xl brass-rim text-enamel-deep font-mono font-bold text-sm tracking-wider shadow-[0_14px_38px_rgba(232,197,103,0.3)] hover:brightness-110 transition"
            >
              <Download className="w-5 h-5" />
              INSTALL PLATEN-v1.0.0.APK
            </a>
          </div>
        </section>
      </main>

      {/* Footer */}
      <footer className="py-8 border-t border-brass-dark/40 bg-espresso-950 text-center font-mono text-xs text-ivory-muted">
        <div className="max-w-6xl mx-auto px-4 flex flex-col sm:flex-row items-center justify-between gap-3">
          <span>PLATEN · 1930s Portable Typewriter & Android IME</span>
          <a href={GITHUB_REPO_URL} target="_blank" rel="noreferrer" className="text-brass-light hover:underline">
            github.com/nzizajules123/PlatenWrite
          </a>
        </div>
      </footer>
    </div>
  )
}
