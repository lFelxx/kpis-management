import { useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { motion } from 'framer-motion';
import { EMERALD, CYAN, AMBER } from './constants';

// ── Tooltip ───────────────────────────────────────────────────────────────────

export function Tooltip({ text }: { text: string }) {
  const [visible, setVisible] = useState(false);
  const [pos, setPos]         = useState({ top: 0, left: 0 });
  const btnRef                = useRef<HTMLButtonElement>(null);

  const updatePos = () => {
    if (!btnRef.current) return;
    const r = btnRef.current.getBoundingClientRect();
    setPos({
      top:  r.top - 8,
      left: r.left + r.width / 2,
    });
  };

  return (
    <span className="inline-flex items-center" style={{ verticalAlign: 'middle' }}>
      <button
        ref={btnRef}
        type="button"
        onMouseEnter={() => { updatePos(); setVisible(true); }}
        onMouseLeave={() => setVisible(false)}
        onFocus={() => { updatePos(); setVisible(true); }}
        onBlur={() => setVisible(false)}
        className="w-3.5 h-3.5 rounded-full inline-flex items-center justify-center cursor-help ml-1 shrink-0"
        style={{ background: 'var(--s-subtle)', border: '1px solid var(--b-subtle)', color: 'var(--t-micro)' }}
        aria-label="Más información"
      >
        <span style={{ fontSize: 8, fontWeight: 900, lineHeight: 1 }}>?</span>
      </button>

      {visible && createPortal(
        <motion.div
          initial={{ opacity: 0, y: 4, scale: 0.95 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          exit={{ opacity: 0 }}
          transition={{ duration: 0.15 }}
          className="fixed z-[9999] w-52 rounded-xl px-3 py-2.5 text-[10px] leading-relaxed pointer-events-none"
          style={{
            top:       pos.top,
            left:      pos.left,
            transform: 'translate(-50%, -100%)',
            background: 'oklch(0.12 0.02 220 / 0.98)',
            border:     '1px solid oklch(1 0 0 / 0.12)',
            color:      'oklch(0.85 0.01 220)',
            boxShadow:  '0 8px 24px oklch(0 0 0 / 0.5)',
          }}
        >
          {text}
          <div
            className="absolute top-full left-1/2 w-2 h-2 rotate-45"
            style={{
              transform:   'translateX(-50%) rotate(45deg)',
              background:  'oklch(0.12 0.02 220 / 0.98)',
              border:      '1px solid oklch(1 0 0 / 0.12)',
              borderTop:   'none',
              borderLeft:  'none',
              marginTop:   -5,
            }}
          />
        </motion.div>,
        document.body
      )}
    </span>
  );
}


// ── SVG: Radial gauge ─────────────────────────────────────────────────────────

export function RadialGauge({
  pct, color, size = 88, label,
}: { pct: number; color: string; size?: number; label?: string }) {
  const r  = size * 0.37;
  const c  = size / 2;
  const circ       = 2 * Math.PI * r;
  const arcRatio   = 240 / 360;
  const trackLen   = circ * arcRatio;
  const fillLen    = trackLen * Math.min(Math.max(pct, 0), 100) / 100;
  const rotation   = 150; // start at 7 o'clock
  const sw         = size * 0.085;

  return (
    <svg width={size} height={size} viewBox={`0 0 ${size} ${size}`} style={{ overflow: 'visible' }}>
      {/* Glow filter */}
      <defs>
        <filter id={`glow-${color.replace('#','')}`} x="-50%" y="-50%" width="200%" height="200%">
          <feGaussianBlur stdDeviation="2" result="blur" />
          <feMerge><feMergeNode in="blur" /><feMergeNode in="SourceGraphic" /></feMerge>
        </filter>
      </defs>

      {/* Track */}
      <circle
        cx={c} cy={c} r={r}
        fill="none"
        stroke={`${color}18`}
        strokeWidth={sw}
        strokeLinecap="round"
        strokeDasharray={`${trackLen} ${circ}`}
        style={{ transform: `rotate(${rotation}deg)`, transformOrigin: `${c}px ${c}px` }}
      />

      {/* Fill */}
      <motion.circle
        cx={c} cy={c} r={r}
        fill="none"
        stroke={color}
        strokeWidth={sw}
        strokeLinecap="round"
        strokeDasharray={`0 ${circ}`}
        style={{
          transform: `rotate(${rotation}deg)`,
          transformOrigin: `${c}px ${c}px`,
          filter: `drop-shadow(0 0 4px ${color}70)`,
        }}
        animate={{ strokeDasharray: `${fillLen} ${circ}` }}
        transition={{ duration: 1.1, ease: 'easeOut', delay: 0.15 }}
      />

      {/* Center % */}
      <text
        x={c} y={c + 4}
        textAnchor="middle" dominantBaseline="middle"
        fill={color} fontSize={size * 0.19} fontWeight="900"
        fontFamily="ui-monospace, monospace" letterSpacing="-1"
      >
        {pct.toFixed(0)}%
      </text>

      {label && (
        <text
          x={c} y={c + size * 0.22}
          textAnchor="middle"
          fill={`${color}55`} fontSize={size * 0.09} fontWeight="700"
          fontFamily="system-ui" letterSpacing="1"
        >
          {label}
        </text>
      )}
    </svg>
  );
}

// ── SVG: Score bar 0→1 ───────────────────────────────────────────────────────

export function ScoreBar({ score, color }: { score: number; color: string }) {
  const pct = Math.min(score, 1) * 100;
  return (
    <div className="flex items-center gap-2">
      <div className="flex-1 h-1.5 rounded-full overflow-hidden" style={{ background: `${color}15` }}>
        <motion.div
          className="h-full rounded-full"
          initial={{ width: 0 }}
          animate={{ width: `${pct}%` }}
          transition={{ duration: 0.9, ease: 'easeOut' }}
          style={{ background: color, boxShadow: `0 0 6px ${color}60` }}
        />
      </div>
      <span className="text-[10px] font-black tabular-nums w-8 text-right shrink-0" style={{ color }}>
        {score.toFixed(2)}
      </span>
    </div>
  );
}

// ── SVG: Confidence meter ─────────────────────────────────────────────────────

export function ConfidenceMeter({ level }: { level: string }) {
  const levels = { low: 1, medium: 2, high: 3 };
  const filled = levels[level as keyof typeof levels] ?? 1;
  const color  = filled === 3 ? EMERALD : filled === 2 ? CYAN : AMBER;
  return (
    <div className="flex items-center gap-1.5">
      {[1, 2, 3].map((i) => (
        <div
          key={i}
          className="h-1.5 rounded-full transition-all duration-500"
          style={{
            width: 16,
            background: i <= filled ? color : `${color}20`,
            boxShadow: i <= filled ? `0 0 5px ${color}60` : 'none',
          }}
        />
      ))}
      <span className="text-[10px] font-bold ml-1 capitalize" style={{ color }}>
        {level === 'low' ? 'baja' : level === 'medium' ? 'media' : 'alta'}
      </span>
    </div>
  );
}


// ── Helpers ───────────────────────────────────────────────────────────────────

export function StatChip({ label, value, color }: { label: string; value: string; color: string }) {
  return (
    <div className="px-3 py-2 rounded-xl" style={{ background: `${color}0a`, border: `1px solid ${color}18` }}>
      <div className="text-[8px] font-black uppercase tracking-[0.2em] mb-0.5" style={{ color: `${color}70` }}>{label}</div>
      <div className="text-xs font-black truncate" style={{ color }}>{value}</div>
    </div>
  );
}

export function TabSkeleton() {
  return (
    <div className="space-y-3 animate-pulse">
      <div className="flex gap-4">
        <div className="w-20 h-20 rounded-full" style={{ background: 'var(--s-subtle)' }} />
        <div className="flex-1 space-y-2 pt-2">
          <div className="h-4 rounded-lg w-3/4" style={{ background: 'var(--s-subtle)' }} />
          <div className="h-3 rounded-lg w-1/2" style={{ background: 'var(--s-subtle)' }} />
          <div className="h-3 rounded-lg w-2/3" style={{ background: 'var(--s-subtle)' }} />
        </div>
      </div>
      {[80, 60, 70, 50].map((w, i) => (
        <div key={i} className="h-4 rounded-lg" style={{ background: 'var(--s-subtle)', width: `${w}%` }} />
      ))}
    </div>
  );
}

export function RadarIdle() {
  return (
    <svg width="64" height="64" viewBox="0 0 64 64" fill="none" aria-hidden="true">
      {[28, 20, 12].map((r) => (
        <circle key={r} cx="32" cy="32" r={r} stroke={`${EMERALD}14`} strokeWidth="1" />
      ))}
      {[0, 45, 90, 135].map((deg) => {
        const rad = (deg * Math.PI) / 180;
        return (
          <line key={deg}
            x1={32 + 28 * Math.cos(rad)} y1={32 + 28 * Math.sin(rad)}
            x2={32 - 28 * Math.cos(rad)} y2={32 - 28 * Math.sin(rad)}
            stroke={`${EMERALD}14`} strokeWidth="1" />
        );
      })}
      <polyline points="8,44 16,38 24,41 32,33 40,36 48,29 56,32"
        fill="none" stroke={`${EMERALD}20`} strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
      <circle cx="32" cy="32" r="2" fill={`${EMERALD}30`} />
    </svg>
  );
}

export function TabEmpty({ label }: { label: string }) {
  return (
    <div className="flex flex-col items-center gap-3 py-10 text-center">
      <RadarIdle />
      <span className="text-[11px] font-bold" style={{ color: 'var(--t-muted)' }}>{label}</span>
    </div>
  );
}
