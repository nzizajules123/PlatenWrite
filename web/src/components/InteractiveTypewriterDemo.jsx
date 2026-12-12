import React, { useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react'
import { Flame, RotateCcw, Stamp, Volume2, VolumeX } from 'lucide-react'
import { typewriterAudio } from '../audio/typewriterAudio'

const ROW_NUM = ['1', '2', '3', '4', '5', '6', '7', '8', '9', '0']
const ROW_1 = ['Q', 'W', 'E', 'R', 'T', 'Y', 'U', 'I', 'O', 'P']
const ROW_2 = ['A', 'S', 'D', 'F', 'G', 'H', 'J', 'K', 'L']
const ROW_3 = ['Z', 'X', 'C', 'V', 'B', 'N', 'M', ',', '.']

const PAPER_THEMES = {
  cream: {
    name: 'Cream Rag',
    bg: 'from-[#F6EFE0] via-[#EDE1C6] to-[#D9C7A3]',
    ink: '#1F1B17',
    red: '#A62420',
  },
  parchment: {
    name: 'Parchment',
    bg: 'from-[#EAD7B1] via-[#DCC292] to-[#C5A571]',
    ink: '#24180E',
    red: '#8F1B16',
  },
  charcoal: {
    name: 'Night Ink',
    bg: 'from-[#23201D] via-[#1A1816] to-[#11100E]',
    ink: '#EFE4CA',
    red: '#E35B52',
  },
}

const INITIAL_TEXT = `CHAPTER ONE: THE MIDNIGHT LETTER

Watch the curved banker's lamp
follow your cursor as you type.
Tap any brass key or use your
real keyboard below.`

function deterministicJitter(idx, code) {
  const s = ((idx * 73856093) ^ (code * 83492791)) >>> 0
  const n1 = (s % 1000) / 1000
  const n2 = ((s >>> 10) % 1000) / 1000
  return {
    y: (n1 * 2 - 1) * 0.75,
    opacity: 0.85 + n2 * 0.15,
  }
}

export default function InteractiveTypewriterDemo() {
  const [text, setText] = useState(INITIAL_TEXT)
  const [shift, setShift] = useState(false)
  const [isRedRibbon, setIsRedRibbon] = useState(false)
  const [lampMode, setLampMode] = useState(true)
  const [lampDimmed, setLampDimmed] = useState(true)
  const [soundOn, setSoundOn] = useState(true)
  const [paperTheme, setPaperTheme] = useState('cream')
  const [stampTray, setStampTray] = useState(false)
  const [strikingBar, setStrikingBar] = useState(false)
  const [pressedKey, setPressedKey] = useState(null)
  const [cursorPt, setCursorPt] = useState({ x: 185, y: 155 })
  const [stamps, setStamps] = useState([
    { id: 'date-1', type: 'DATE', label: 'DEC 12', top: 14, right: 86, rot: 5 },
    { id: 'draft-1', type: 'DRAFT', label: 'DRAFT', top: 44, right: 78, rot: -10 },
    { id: 'wax-1', type: 'WAX', label: 'SEAL', top: 20, right: 16, rot: -4 },
  ])

  const lampTimerRef = useRef(null)
  const paperStageRef = useRef(null)
  const paperScrollRef = useRef(null)
  const cursorCaretRef = useRef(null)
  const strikeTimerRef = useRef(null)

  useEffect(() => {
    typewriterAudio.enabled = soundOn
  }, [soundOn])

  // Measure the live cursor caret coordinates so the curved desk lamp tracks where the typer is
  useLayoutEffect(() => {
    if (paperScrollRef.current) {
      paperScrollRef.current.scrollTop = paperScrollRef.current.scrollHeight
    }
    if (cursorCaretRef.current && paperStageRef.current) {
      const stageRect = paperStageRef.current.getBoundingClientRect()
      const caretRect = cursorCaretRef.current.getBoundingClientRect()
      const cx = Math.max(48, Math.min(stageRect.width - 36, caretRect.left - stageRect.left + 4))
      const cy = Math.max(54, Math.min(stageRect.height - 24, caretRect.top - stageRect.top + 6))
      setCursorPt({ x: cx, y: cy })
    }
  }, [text])

  const triggerLampActivity = () => {
    if (!lampMode) return
    setLampDimmed(true)
    if (lampTimerRef.current) clearTimeout(lampTimerRef.current)
    lampTimerRef.current = setTimeout(() => setLampDimmed(false), 2500)
  }

  const triggerTypebar = () => {
    setStrikingBar(true)
    if (strikeTimerRef.current) clearTimeout(strikeTimerRef.current)
    strikeTimerRef.current = setTimeout(() => setStrikingBar(false), 75)
  }

  const handleChar = (rawChar) => {
    const out = shift ? rawChar.toUpperCase() : rawChar.toLowerCase()
    if (shift) setShift(false)
    typewriterAudio.playKey(false)
    triggerTypebar()
    triggerLampActivity()

    setText((prev) => {
      const currentLine = prev.split('\n').pop() || ''
      if (currentLine.length === 35) typewriterAudio.playBell()
      if (currentLine.length >= 40) {
        typewriterAudio.playReturn()
        return prev + '\n' + out
      }
      return prev + out
    })
  }

  const handleSpace = () => {
    typewriterAudio.playSpace()
    triggerLampActivity()
    setText((prev) => prev + ' ')
  }

  const handleBackspace = () => {
    typewriterAudio.playKey(true)
    triggerLampActivity()
    setText((prev) => prev.slice(0, -1))
  }

  const handleReturn = () => {
    typewriterAudio.playReturn()
    triggerLampActivity()
    setText((prev) => prev + '\n')
  }

  const addStamp = (type) => {
    typewriterAudio.playReturn()
    const today = new Date().toLocaleDateString('en-US', { month: 'short', day: '2-digit' }).toUpperCase()
    const label = type === 'DATE' ? today : type
    setStamps((prev) => [
      ...prev,
      {
        id: `${type}-${Date.now()}`,
        type,
        label,
        top: 18 + Math.floor(Math.random() * 90),
        right: 20 + Math.floor(Math.random() * 110),
        rot: Math.floor(Math.random() * 24 - 12),
      },
    ])
  }

  const handlePhysicalKeyDown = (e) => {
    if (e.metaKey || e.ctrlKey || e.altKey) return
    if (e.key === 'Backspace') {
      e.preventDefault()
      handleBackspace()
    } else if (e.key === 'Enter') {
      e.preventDefault()
      handleReturn()
    } else if (e.key === ' ') {
      e.preventDefault()
      handleSpace()
    } else if (e.key.length === 1) {
      e.preventDefault()
      setPressedKey(e.key.toUpperCase())
      setTimeout(() => setPressedKey(null), 90)
      typewriterAudio.playKey(false)
      triggerTypebar()
      triggerLampActivity()
      setText((prev) => {
        const currentLine = prev.split('\n').pop() || ''
        if (currentLine.length === 35) typewriterAudio.playBell()
        if (currentLine.length >= 40) {
          typewriterAudio.playReturn()
          return prev + '\n' + e.key
        }
        return prev + e.key
      })
    }
  }

  const theme = PAPER_THEMES[paperTheme]
  const renderedChars = useMemo(() => {
    return text.split('').map((ch, idx) => {
      if (ch === '\n') return <br key={idx} />
      const { y, opacity } = deterministicJitter(idx, ch.charCodeAt(0))
      return (
        <span
          key={idx}
          style={{
            display: 'inline-block',
            transform: `translateY(${y.toFixed(2)}px)`,
            opacity: opacity.toFixed(2),
            whiteSpace: 'pre',
          }}
        >
          {ch}
        </span>
      )
    })
  }, [text])

  // Compute curved Bézier light beam geometry from top-left banker's lamp (22, 10) to live cursorPt
  const lampX = 22
  const lampY = 10
  const dx = cursorPt.x - lampX
  const dy = cursorPt.y - lampY
  const dist = Math.hypot(dx, dy) || 1
  const angleRad = Math.atan2(dy, dx)
  const angleDeg = (angleRad * 180) / Math.PI
  const px = -Math.sin(angleRad)
  const py = Math.cos(angleRad)
  const startHalf = 14
  const endHalf = 86
  const midX = (lampX + cursorPt.x) * 0.5
  const midY = (lampY + cursorPt.y) * 0.5
  const bow = dist * 0.16

  const uStartX = lampX + px * startHalf
  const uStartY = lampY + py * startHalf
  const lStartX = lampX - px * startHalf
  const lStartY = lampY - py * startHalf
  const uEndX = cursorPt.x + px * endHalf
  const uEndY = cursorPt.y + py * endHalf
  const lEndX = cursorPt.x - px * endHalf
  const lEndY = cursorPt.y - py * endHalf

  const uCtrlX = midX + px * (endHalf * 0.58 + bow * 0.35)
  const uCtrlY = midY + py * (endHalf * 0.58 - bow * 0.2)
  const lCtrlX = midX - px * (endHalf * 0.45 - bow * 0.55)
  const lCtrlY = midY - py * (endHalf * 0.45 + bow * 0.25)

  const leadX = cursorPt.x + Math.cos(angleRad) * (endHalf * 0.48)
  const leadY = cursorPt.y + Math.sin(angleRad) * (endHalf * 0.48)

  const curvedBeamD = `M ${uStartX.toFixed(1)} ${uStartY.toFixed(1)} Q ${uCtrlX.toFixed(1)} ${uCtrlY.toFixed(1)} ${uEndX.toFixed(1)} ${uEndY.toFixed(1)} Q ${leadX.toFixed(1)} ${leadY.toFixed(1)} ${lEndX.toFixed(1)} ${lEndY.toFixed(1)} Q ${lCtrlX.toFixed(1)} ${lCtrlY.toFixed(1)} ${lStartX.toFixed(1)} ${lStartY.toFixed(1)} Z`

  return (
    <div className="flex flex-col items-center">
      {/* Interactive Phone Frame */}
      <div
        tabIndex={0}
        onKeyDown={handlePhysicalKeyDown}
        className="relative w-full max-w-[380px] rounded-[42px] border-[7px] border-[#1f1c19] bg-espresso-900 shadow-[0_32px_90px_rgba(0,0,0,0.9),0_0_0_1px_rgba(232,197,103,0.28)] overflow-hidden outline-none focus:ring-2 focus:ring-brass-bright/70 select-none"
      >
        {/* Top Phone Camera */}
        <div className="flex items-center justify-center pt-2.5 pb-1 bg-espresso-950">
          <div className="h-3.5 w-3.5 rounded-full bg-black border border-white/10" />
        </div>

        {/* Mini Brass Studio Toolbar */}
        <div className="flex items-center justify-between gap-1 px-2.5 py-1.5 bg-espresso-950 border-b border-brass-dark/45 text-[10px] font-mono font-bold tracking-wider">
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={() => setStampTray((v) => !v)}
              className={`px-2 py-1 rounded border transition ${
                stampTray
                  ? 'border-brass-bright bg-brass-mid/30 text-brass-light'
                  : 'border-brass-dark/70 bg-espresso-900 text-ivory-muted hover:border-brass-mid'
              }`}
            >
              <span className="inline-flex items-center gap-1">
                <Stamp className="w-3 h-3" /> STAMPS
              </span>
            </button>
            <button
              type="button"
              onClick={() => {
                setLampMode((v) => !v)
                setLampDimmed(true)
              }}
              className={`px-2 py-1 rounded border transition ${
                lampMode
                  ? 'border-emeraldLamp-300 bg-emeraldLamp-700/60 text-brass-light'
                  : 'border-brass-dark/70 bg-espresso-900 text-ivory-muted hover:border-brass-mid'
              }`}
            >
              <span className="inline-flex items-center gap-1">
                <Flame className="w-3 h-3" /> LAMP
              </span>
            </button>
            <button
              type="button"
              onClick={() =>
                setPaperTheme((t) => (t === 'cream' ? 'parchment' : t === 'parchment' ? 'charcoal' : 'cream'))
              }
              className="px-2 py-1 rounded border border-brass-dark/70 bg-espresso-900 text-ivory-muted hover:border-brass-mid"
            >
              {theme.name.split(' ')[0].toUpperCase()}
            </button>
          </div>
          <div className="flex items-center gap-1">
            <button
              type="button"
              onClick={() => setSoundOn((v) => !v)}
              title="Toggle mechanical sound"
              className="p-1 rounded border border-brass-dark/70 bg-espresso-900 text-brass-bright hover:border-brass-mid"
            >
              {soundOn ? <Volume2 className="w-3.5 h-3.5" /> : <VolumeX className="w-3.5 h-3.5" />}
            </button>
            <button
              type="button"
              onClick={() => {
                typewriterAudio.playReturn()
                setText('')
              }}
              title="Fresh sheet"
              className="p-1 rounded border border-brass-dark/70 bg-espresso-900 text-ivory-muted hover:border-brass-mid"
            >
              <RotateCcw className="w-3.5 h-3.5" />
            </button>
          </div>
        </div>

        {/* Collapsible Stamp Tray */}
        {stampTray && (
          <div className="flex flex-wrap items-center gap-1.5 px-3 py-2 bg-[#160e09] border-b border-brass-dark/60 text-[10px] font-typewriter">
            {['DRAFT', 'CONFIDENTIAL', 'URGENT', 'DATE'].map((type) => (
              <button
                key={type}
                type="button"
                onClick={() => addStamp(type)}
                className="px-2 py-0.5 rounded border border-wax-crimson text-[#e06057] bg-[#24130f] hover:bg-[#361b15]"
              >
                + {type}
              </button>
            ))}
            <button
              type="button"
              onClick={() => addStamp('WAX')}
              className="px-2 py-0.5 rounded border border-wax-highlight text-ivory-light bg-wax-crimson/70 hover:bg-wax-crimson"
            >
              ● WAX SEAL
            </button>
          </div>
        )}

        {/* Rag Paper Stage with Curved Tracking Banker's Lamp */}
        <div
          ref={paperStageRef}
          className="relative px-4 pt-3 bg-gradient-to-b from-espresso-700/60 via-espresso-800 to-espresso-950 overflow-hidden"
        >
          <div
            ref={paperScrollRef}
            className={`paper-deckle relative h-[230px] overflow-y-auto px-5 pt-10 pb-8 bg-gradient-to-b ${theme.bg} shadow-[0_10px_28px_rgba(0,0,0,0.75)]`}
          >
            {/* Placed Stamps & Wax Seal */}
            {stamps.map((s) => (
              <button
                key={s.id}
                type="button"
                title="Click to remove stamp"
                onClick={() => setStamps((prev) => prev.filter((item) => item.id !== s.id))}
                style={{
                  top: `${s.top}px`,
                  right: `${s.right}px`,
                  transform: `rotate(${s.rot}deg)`,
                }}
                className="absolute z-10 cursor-pointer transition hover:scale-105"
              >
                {s.type === 'WAX' ? (
                  <div className="w-12 h-12 rounded-full bg-gradient-to-br from-wax-highlight via-wax-crimson to-wax-deep shadow-[2px_4px_8px_rgba(0,0,0,0.5)] flex items-center justify-center border-2 border-wax-deep/70">
                    <div className="w-8 h-8 rounded-full border border-wax-highlight/50 flex items-center justify-center text-[9px] font-typewriter text-ivory-light/80">
                      P
                    </div>
                  </div>
                ) : (
                  <div
                    className={`px-2 py-0.5 rounded-sm border-2 font-typewriter font-bold tracking-widest ${
                      s.type === 'DATE'
                        ? 'border-[#563A28]/70 text-[#563A28]/80 text-[9px]'
                        : 'border-wax-crimson/85 text-wax-crimson/90 text-[12px]'
                    }`}
                  >
                    {s.label}
                  </div>
                )}
              </button>
            ))}

            {/* Stamped Typewriter Text + Live Tracked Caret */}
            <div
              className="font-typewriter text-[12.5px] leading-[1.55] break-words"
              style={{ color: isRedRibbon ? theme.red : theme.ink }}
            >
              {renderedChars}
              <span
                ref={cursorCaretRef}
                className="inline-block w-2 h-0.5 ml-0.5 align-baseline animate-pulse"
                style={{ backgroundColor: isRedRibbon ? theme.red : theme.ink }}
              />
            </div>
          </div>

          {/* Curved Tracking Banker's Lamp Beam & Angled Elliptical Pool */}
          {lampMode && (
            <svg
              className="pointer-events-none absolute inset-0 w-full h-full transition-opacity duration-500"
              style={{ opacity: lampDimmed ? 0.94 : 0.34 }}
            >
              <defs>
                <radialGradient id="lampVignette" cx={cursorPt.x} cy={cursorPt.y} r="235" gradientUnits="userSpaceOnUse">
                  <stop offset="0%" stopColor="#080503" stopOpacity="0" />
                  <stop offset="32%" stopColor="#080503" stopOpacity="0.12" />
                  <stop offset="68%" stopColor="#070402" stopOpacity="0.68" />
                  <stop offset="100%" stopColor="#040201" stopOpacity="0.92" />
                </radialGradient>
                <linearGradient id="curvedBeamGrad" x1={lampX} y1={lampY} x2={leadX} y2={leadY} gradientUnits="userSpaceOnUse">
                  <stop offset="0%" stopColor="#FFF0C4" stopOpacity="0.34" />
                  <stop offset="48%" stopColor="#E8C567" stopOpacity="0.17" />
                  <stop offset="88%" stopColor="#D49435" stopOpacity="0.08" />
                  <stop offset="100%" stopColor="#D49435" stopOpacity="0" />
                </linearGradient>
                <radialGradient id="ellipsePool" cx="50%" cy="50%" r="50%">
                  <stop offset="0%" stopColor="#FFF2CC" stopOpacity="0.30" />
                  <stop offset="50%" stopColor="#E8C567" stopOpacity="0.14" />
                  <stop offset="100%" stopColor="#E8C567" stopOpacity="0" />
                </radialGradient>
                <radialGradient id="bulbHalo" cx="50%" cy="50%" r="50%">
                  <stop offset="0%" stopColor="#FFF5D6" stopOpacity="0.55" />
                  <stop offset="55%" stopColor="#E8C567" stopOpacity="0.18" />
                  <stop offset="100%" stopColor="#E8C567" stopOpacity="0" />
                </radialGradient>
              </defs>

              {/* Dark vignette centered on the live cursor */}
              <rect width="100%" height="100%" fill="url(#lampVignette)" />

              {/* Curved Bézier light shaft bending toward the active letter */}
              <path d={curvedBeamD} fill="url(#curvedBeamGrad)" />

              {/* Tilted elliptical pool of light on the paper */}
              <ellipse
                cx={cursorPt.x}
                cy={cursorPt.y}
                rx="96"
                ry="62"
                fill="url(#ellipsePool)"
                transform={`rotate(${angleDeg.toFixed(1)} ${cursorPt.x.toFixed(1)} ${cursorPt.y.toFixed(1)})`}
              />

              {/* Top-left emerald-glass & brass banker's lamp shade */}
              <circle cx={lampX} cy={lampY} r="44" fill="url(#bulbHalo)" />
              <path d="M 4 2 Q 22 0 42 12 L 32 22 Q 16 14 2 16 Z" fill="#17543F" stroke="#E8C567" strokeWidth="1.2" />
            </svg>
          )}
        </div>

        {/* Mechanical Platen Roller + Dual Ribbon + Semi-Circular Type-Bar Basket */}
        <div className="relative bg-gradient-to-b from-[#1e1d1b] via-[#11100f] to-[#080807] pt-1 pb-2 border-b-2 border-brass-mid/80">
          <div className="mx-3 h-4 rounded-sm bg-gradient-to-b from-[#070707] via-[#3a3835] to-[#0a0a09] relative flex items-center">
            <div className="w-full h-[2px] bg-gradient-to-r from-[#3a3936] via-[#d2cec5] to-[#3a3936]" />
            <button
              type="button"
              onClick={handleReturn}
              title="Carriage Return Lever"
              className="absolute -left-1 top-1 h-7 w-9 border-l-[3px] border-b-[3px] border-[#b8b4ac] rounded-bl-lg hover:border-brass-bright transition"
            />
          </div>

          <div className="relative h-14 mx-4 mt-1 flex items-center justify-between overflow-hidden">
            <div className="w-9 h-9 rounded-full border-2 border-brass-mid bg-enamel-deep flex items-center justify-center shadow-inner">
              <div className="w-2.5 h-2.5 rounded-full bg-brass-bright" />
            </div>

            <svg viewBox="0 0 180 70" className="w-44 h-14">
              <rect x="8" y="4" width="164" height="4" fill="#171615" />
              <rect x="8" y="8" width="164" height="4" fill={isRedRibbon ? '#b8251e' : '#631814'} />
              {Array.from({ length: 21 }).map((_, idx) => {
                const angle = ((18 + (idx / 20) * 144) * Math.PI) / 180
                const x1 = 90 + Math.cos(angle) * 24
                const y1 = 16 + Math.sin(angle) * 24
                const x2 = 90 + Math.cos(angle) * 52
                const y2 = 16 + Math.sin(angle) * 52
                return (
                  <line
                    key={idx}
                    x1={x1}
                    y1={y1}
                    x2={x2}
                    y2={y2}
                    stroke="#8c887f"
                    strokeWidth="1.4"
                    strokeLinecap="round"
                  />
                )
              })}
              {strikingBar && (
                <g>
                  <line x1="90" y1="62" x2="90" y2="8" stroke="#f0ede6" strokeWidth="3.2" strokeLinecap="round" />
                  <rect x="86" y="4" width="8" height="9" rx="1.5" fill="#e8c567" />
                </g>
              )}
            </svg>

            <div className="w-9 h-9 rounded-full border-2 border-brass-mid bg-enamel-deep flex items-center justify-center shadow-inner">
              <div className="w-2.5 h-2.5 rounded-full bg-brass-bright" />
            </div>
          </div>
        </div>

        {/* Circular Concave Brass-Rimmed Keyboard */}
        <div className="px-2 pt-2.5 pb-4 bg-gradient-to-b from-[#0b0a09] via-enamel-black to-[#080707] space-y-1.5">
          <div className="grid grid-cols-10 gap-1">
            {ROW_NUM.map((k) => (
              <BrassKey key={k} label={k} small active={pressedKey === k} onClick={() => handleChar(k)} />
            ))}
          </div>
          <div className="grid grid-cols-10 gap-1">
            {ROW_1.map((k) => (
              <BrassKey key={k} label={k} active={pressedKey === k} onClick={() => handleChar(k)} />
            ))}
          </div>
          <div className="grid grid-cols-9 gap-1 px-3">
            {ROW_2.map((k) => (
              <BrassKey key={k} label={k} active={pressedKey === k} onClick={() => handleChar(k)} />
            ))}
          </div>
          <div className="flex items-center gap-1">
            <BrassKey
              label="⇧"
              highlighted={shift}
              className="w-9"
              onClick={() => {
                typewriterAudio.playKey(true)
                setShift((s) => !s)
              }}
            />
            <div className="grid grid-cols-9 gap-1 flex-1">
              {ROW_3.map((k) => (
                <BrassKey key={k} label={k} active={pressedKey === k} onClick={() => handleChar(k)} />
              ))}
            </div>
            <BrassKey label="⌫" className="w-9" onClick={handleBackspace} />
          </div>
          <div className="flex items-center gap-1.5 pt-1 px-1">
            <button
              type="button"
              onClick={() => setIsRedRibbon((r) => !r)}
              title="Toggle Black / Red Ink Ribbon"
              className="h-9 w-11 rounded-full brass-rim p-[2px] active:translate-y-0.5 transition"
            >
              <div className="w-full h-full rounded-full bg-enamel-deep flex items-center justify-center">
                <span
                  className={`w-3.5 h-3.5 rounded-full border border-brass-bright ${
                    isRedRibbon ? 'bg-wax-crimson' : 'bg-[#2a2826]'
                  }`}
                />
              </div>
            </button>

            <button
              type="button"
              onClick={handleSpace}
              className="flex-1 h-9 rounded-full brass-rim p-[2px] shadow-[0_3px_6px_rgba(0,0,0,0.8)] active:translate-y-0.5 transition"
            >
              <div className="w-full h-full rounded-full bg-gradient-to-b from-[#2b2825] via-[#141210] to-[#0a0908] flex items-center justify-center font-mono font-bold text-[9px] tracking-[0.25em] text-brass-bright/55">
                ◀ PLATEN ▶
              </div>
            </button>

            <button
              type="button"
              onClick={handleReturn}
              className="h-9 w-14 rounded-full brass-rim p-[2px] shadow-[0_3px_6px_rgba(0,0,0,0.8)] active:translate-y-0.5 transition"
            >
              <div className="w-full h-full rounded-full bg-gradient-to-b from-[#4a3714] to-[#281d09] flex items-center justify-center font-mono font-bold text-sm text-brass-light">
                ⏎
              </div>
            </button>
          </div>
        </div>
      </div>

      <p className="mt-3 text-xs font-mono text-brass-bright/80 text-center">
        Click the phone and type on your keyboard — watch the curved emerald lamp follow every letter.
      </p>
    </div>
  )
}

function BrassKey({ label, small = false, active = false, highlighted = false, className = '', onClick }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`brass-rim rounded-full p-[2px] shadow-[0_3px_5px_rgba(0,0,0,0.85)] active:translate-y-0.5 transition ${
        small ? 'h-7' : 'h-8'
      } ${active ? 'translate-y-0.5 brightness-125' : ''} ${className}`}
    >
      <div
        className={`w-full h-full rounded-full key-concave flex items-center justify-center font-mono font-bold ${
          small ? 'text-[10px]' : 'text-[12px]'
        } ${highlighted ? 'text-brass-light ring-1 ring-brass-bright/70' : 'text-ivory-light'}`}
      >
        {label}
      </div>
    </button>
  )
}
