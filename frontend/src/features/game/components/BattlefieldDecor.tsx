/**
 * Original inline SVG battlefield effects (zero heavy raster images).
 * Purely decorative (aria-hidden), GPU-friendly transform/opacity animations.
 */

export function StoneNoiseLayer() {
  return (
    <svg className="bf-stone-noise" aria-hidden="true" width="100%" height="100%">
      <filter id="bf-rock-grain">
        <feTurbulence type="fractalNoise" baseFrequency="0.72" numOctaves="3" stitchTiles="stitch" />
        <feColorMatrix type="saturate" values="0" />
      </filter>
      <rect width="100%" height="100%" filter="url(#bf-rock-grain)" opacity="0.22" />
    </svg>
  )
}

export function ClawSlashSvg() {
  return (
    <svg className="bf-claw-marks" viewBox="0 0 260 120" fill="none" aria-hidden="true">
      <path d="M40 16C74 44 102 68 128 106" stroke="url(#clawGrad)" strokeWidth="7" strokeLinecap="round" />
      <path d="M98 10C128 40 156 68 182 110" stroke="url(#clawGrad)" strokeWidth="8.5" strokeLinecap="round" />
      <path d="M158 18C184 44 208 68 228 102" stroke="url(#clawGrad)" strokeWidth="6.5" strokeLinecap="round" />
      <defs>
        <linearGradient id="clawGrad" x1="0" y1="0" x2="260" y2="120" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#ef4444" stopOpacity="0.05" />
          <stop offset="50%" stopColor="#dc2626" stopOpacity="0.48" />
          <stop offset="100%" stopColor="#7f1d1d" stopOpacity="0.05" />
        </linearGradient>
      </defs>
    </svg>
  )
}

export function LavaFissureSvg() {
  return (
    <svg className="bf-lava-fissure" viewBox="0 0 1200 32" preserveAspectRatio="none" aria-hidden="true">
      <path
        d="M0 16 L80 12 L140 20 L230 9 L310 22 L405 11 L495 19 L580 8 L625 22 L710 10 L815 21 L920 12 L1010 20 L1105 11 L1200 17"
        stroke="url(#lavaGlow)"
        strokeWidth="6"
        fill="none"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <path
        d="M0 16 L80 12 L140 20 L230 9 L310 22 L405 11 L495 19 L580 8 L625 22 L710 10 L815 21 L920 12 L1010 20 L1105 11 L1200 17"
        stroke="#fef08a"
        strokeWidth="1.6"
        fill="none"
        opacity="0.88"
      />
      <defs>
        <linearGradient id="lavaGlow" x1="0" y1="0" x2="1200" y2="0" gradientUnits="userSpaceOnUse">
          <stop offset="0%" stopColor="#7c2d12" stopOpacity="0.2" />
          <stop offset="28%" stopColor="#ea580c" stopOpacity="0.85" />
          <stop offset="50%" stopColor="#fbbf24" stopOpacity="1" />
          <stop offset="72%" stopColor="#ea580c" stopOpacity="0.85" />
          <stop offset="100%" stopColor="#7c2d12" stopOpacity="0.2" />
        </linearGradient>
      </defs>
    </svg>
  )
}

export function TorchSconce({ side }: { side: 'left' | 'right' }) {
  return (
    <div className={`bf-torch is-${side}`} aria-hidden="true">
      <div className="bf-torch-flame" />
      <svg viewBox="0 0 24 44" width="20" height="36" fill="none">
        <path d="M8 14H16L14 40H10L8 14Z" fill="#2d1f16" stroke="#d4a24c" strokeWidth="1.2" />
        <path d="M6 12H18L16 17H8L6 12Z" fill="#5c3f1d" stroke="#f5cb6c" strokeWidth="1.2" />
      </svg>
    </div>
  )
}

export function GoldCorners() {
  return (
    <>
      <span className="bf-corner c-tl" aria-hidden="true" />
      <span className="bf-corner c-tr" aria-hidden="true" />
      <span className="bf-corner c-bl" aria-hidden="true" />
      <span className="bf-corner c-br" aria-hidden="true" />
    </>
  )
}

export function EmberField() {
  return (
    <div className="bf-embers" aria-hidden="true">
      {Array.from({ length: 12 }).map((_, i) => (
        <span
          key={i}
          className="bf-ember"
          style={{
            left: `${8 + i * 7.8}%`,
            animationDelay: `${(i % 6) * 0.65}s`,
            animationDuration: `${3.2 + (i % 4) * 0.7}s`,
          }}
        />
      ))}
    </div>
  )
}

export function CrossedBatsIcon({ size = 26 }: { size?: number }) {
  return (
    <svg viewBox="0 0 40 40" width={size} height={size} fill="none" aria-hidden="true">
      <path d="M20 3L35 9.5V21C35 29.8 28.4 35.2 20 37.5C11.6 35.2 5 29.8 5 21V9.5L20 3Z" fill="rgba(13,24,44,0.85)" stroke="#f5cb6c" strokeWidth="2" />
      <path d="M12 27L27 12" stroke="#fde68a" strokeWidth="2.8" strokeLinecap="round" />
      <path d="M28 27L13 12" stroke="#d4a24c" strokeWidth="2.8" strokeLinecap="round" />
      <circle cx="20" cy="24.5" r="3" fill="#f97316" stroke="#fef08a" strokeWidth="1" />
    </svg>
  )
}

