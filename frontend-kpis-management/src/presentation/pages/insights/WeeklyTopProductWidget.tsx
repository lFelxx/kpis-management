import { motion } from 'framer-motion';
import { EMERALD } from './constants';

// ── Weekly top product widget ─────────────────────────────────────────────────


export function WeeklyTopProductWidget({ sku, qty }: { sku: string; qty: number }) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 10 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.5, delay: 0.22 }}
      className="relative overflow-hidden rounded-2xl mb-4"
      style={{
        background: 'linear-gradient(110deg, #051a10 0%, #04120b 60%, #0d0d0d 100%)',
        border: `1px solid ${EMERALD}40`,
        boxShadow: `0 0 0 1px ${EMERALD}08, 0 8px 40px #00000055, inset 0 1px 0 ${EMERALD}20`,
      }}
    >
      {/* Left glow */}
      <div className="absolute inset-0 pointer-events-none" style={{
        background: `radial-gradient(ellipse 40% 140% at -8% 50%, ${EMERALD}18 0%, transparent 65%)`,
      }} />
      {/* Top shimmer */}
      <div className="absolute top-0 inset-x-0 h-px" style={{
        background: `linear-gradient(90deg, transparent 5%, ${EMERALD}50 35%, ${EMERALD}50 65%, transparent 95%)`,
      }} />

      <div className="relative z-10 flex items-center gap-4 px-5 py-4">

        {/* Icon block */}
        <div className="shrink-0 flex flex-col items-center gap-1">
          <motion.div
            animate={{ boxShadow: [`0 0 8px ${EMERALD}30`, `0 0 22px ${EMERALD}60`, `0 0 8px ${EMERALD}30`] }}
            transition={{ duration: 2.8, repeat: Infinity, ease: 'easeInOut' }}
            className="w-11 h-11 rounded-xl flex items-center justify-center"
            style={{
              background: `linear-gradient(135deg, ${EMERALD}28, ${EMERALD}0a)`,
              border: `1px solid ${EMERALD}50`,
            }}
          >
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <path
                d="M12 2.5l2.6 5.3 5.9.85-4.25 4.15 1 5.87L12 15.8l-5.25 2.77 1-5.87L3.5 8.65l5.9-.85z"
                fill={EMERALD} stroke={EMERALD} strokeWidth="0.6" strokeLinejoin="round"
              />
            </svg>
          </motion.div>
          <span className="text-[7px] font-black uppercase tracking-widest" style={{ color: `${EMERALD}80` }}>
            Semana
          </span>
        </div>

        {/* SKU */}
        <div className="flex-1 min-w-0">
          <div className="text-[8px] font-black uppercase tracking-[0.35em] mb-1.5" style={{ color: `${EMERALD}70` }}>
            Top producto de la semana · Tienda
          </div>
          <div
            className="font-mono text-xl font-black tracking-tight leading-none"
            style={{ color: EMERALD, textShadow: `0 0 28px ${EMERALD}55` }}
          >
            {sku}
          </div>
        </div>

        {/* Qty badge */}
        <div
          className="shrink-0 flex flex-col items-center px-4 py-2.5 rounded-xl"
          style={{ background: `${EMERALD}0e`, border: `1px solid ${EMERALD}28` }}
        >
          <span className="text-2xl font-black tabular-nums leading-none" style={{ color: EMERALD }}>
            {qty}
          </span>
          <span className="text-[7px] font-black uppercase tracking-widest mt-0.5" style={{ color: `${EMERALD}70` }}>
            uds
          </span>
        </div>

      </div>
    </motion.div>
  );
}
