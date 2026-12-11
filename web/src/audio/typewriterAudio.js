// Zero-lag Web Audio API mechanical typewriter synthesizer for the interactive web demo.

class TypewriterWebAudio {
  constructor() {
    this.ctx = null
    this.enabled = true
  }

  ensureCtx() {
    if (typeof window === 'undefined') return null
    if (!this.ctx) {
      const AudioCtx = window.AudioContext || window.webkitAudioContext
      if (AudioCtx) this.ctx = new AudioCtx()
    }
    if (this.ctx && this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => {})
    }
    return this.ctx
  }

  playKey(soft = false) {
    if (!this.enabled) return
    const ctx = this.ensureCtx()
    if (!ctx) return

    const now = ctx.currentTime
    const jitter = 0.95 + Math.random() * 0.1
    const vol = soft ? 0.18 : 0.34

    // Short filtered noise burst (metal slug striking platen)
    const bufferSize = Math.floor(ctx.sampleRate * 0.055)
    const buffer = ctx.createBuffer(1, bufferSize, ctx.sampleRate)
    const data = buffer.getChannelData(0)
    for (let i = 0; i < bufferSize; i++) {
      const t = i / ctx.sampleRate
      data[i] = (Math.random() * 2 - 1) * Math.exp(-t * 170)
    }

    const noise = ctx.createBufferSource()
    noise.buffer = buffer
    noise.playbackRate.value = jitter

    const filter = ctx.createBiquadFilter()
    filter.type = 'bandpass'
    filter.frequency.value = 1850 * jitter
    filter.Q.value = 1.2

    const gain = ctx.createGain()
    gain.gain.setValueAtTime(vol, now)
    gain.gain.exponentialRampToValueAtTime(0.001, now + 0.055)

    noise.connect(filter)
    filter.connect(gain)
    gain.connect(ctx.destination)
    noise.start(now)

    // Low mechanical body thunk
    const osc = ctx.createOscillator()
    const oscGain = ctx.createGain()
    osc.type = 'triangle'
    osc.frequency.setValueAtTime(165 * jitter, now)
    osc.frequency.exponentialRampToValueAtTime(62, now + 0.04)
    oscGain.gain.setValueAtTime(vol * 0.7, now)
    oscGain.gain.exponentialRampToValueAtTime(0.001, now + 0.042)
    osc.connect(oscGain)
    oscGain.connect(ctx.destination)
    osc.start(now)
    osc.stop(now + 0.045)
  }

  playSpace() {
    if (!this.enabled) return
    const ctx = this.ensureCtx()
    if (!ctx) return
    const now = ctx.currentTime
    const osc = ctx.createOscillator()
    const gain = ctx.createGain()
    osc.type = 'sine'
    osc.frequency.setValueAtTime(115, now)
    osc.frequency.exponentialRampToValueAtTime(48, now + 0.06)
    gain.gain.setValueAtTime(0.28, now)
    gain.gain.exponentialRampToValueAtTime(0.001, now + 0.065)
    osc.connect(gain)
    gain.connect(ctx.destination)
    osc.start(now)
    osc.stop(now + 0.07)
  }

  playReturn() {
    if (!this.enabled) return
    const ctx = this.ensureCtx()
    if (!ctx) return
    const now = ctx.currentTime

    // Carriage zip slide
    const len = Math.floor(ctx.sampleRate * 0.28)
    const buf = ctx.createBuffer(1, len, ctx.sampleRate)
    const ch = buf.getChannelData(0)
    for (let i = 0; i < len; i++) {
      const t = i / len
      const env = Math.sin(Math.PI * t)
      ch[i] = (Math.random() * 2 - 1) * env * 0.28
    }
    const src = ctx.createBufferSource()
    src.buffer = buf
    const bp = ctx.createBiquadFilter()
    bp.type = 'bandpass'
    bp.frequency.setValueAtTime(900, now)
    bp.frequency.linearRampToValueAtTime(1700, now + 0.26)
    src.connect(bp)
    bp.connect(ctx.destination)
    src.start(now)

    // Margin stop thud
    const osc = ctx.createOscillator()
    const g = ctx.createGain()
    osc.type = 'triangle'
    osc.frequency.setValueAtTime(92, now + 0.24)
    osc.frequency.exponentialRampToValueAtTime(40, now + 0.34)
    g.gain.setValueAtTime(0.35, now + 0.24)
    g.gain.exponentialRampToValueAtTime(0.001, now + 0.35)
    osc.connect(g)
    g.connect(ctx.destination)
    osc.start(now + 0.24)
    osc.stop(now + 0.36)
  }

  playBell() {
    if (!this.enabled) return
    const ctx = this.ensureCtx()
    if (!ctx) return
    const now = ctx.currentTime
    ;[2093, 3141, 5235].forEach((freq, idx) => {
      const osc = ctx.createOscillator()
      const g = ctx.createGain()
      osc.type = 'sine'
      osc.frequency.setValueAtTime(freq, now)
      g.gain.setValueAtTime(0.16 / (idx + 1), now)
      g.gain.exponentialRampToValueAtTime(0.0005, now + 0.85)
      osc.connect(g)
      g.connect(ctx.destination)
      osc.start(now)
      osc.stop(now + 0.88)
    })
  }
}

export const typewriterAudio = new TypewriterWebAudio()
