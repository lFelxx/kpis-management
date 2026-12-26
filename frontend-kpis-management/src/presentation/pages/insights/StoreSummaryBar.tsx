import { motion } from 'framer-motion';
import { useStoreClosing } from '../../hooks/useStoreClosing';
import { formatCurrency } from '../../lib/format';
import { EMERALD, CYAN, AMBER, RED, ORANGE } from './constants';
import { RadialGauge } from './shared';
import { RiskBadge } from './RiskSection';

// ── Store summary bar ─────────────────────────────────────────────────────────

export function StoreSummaryBar({ year, month }: { year: number; month: number }) {
  const { storeClosing, loading } = useStoreClosing(year, month);

  if (loading) {
    return <div className="h-24 rounded-2xl animate-pulse mb-6" style={{ background: 'var(--s-subtle)' }} />;
  }
  if (!storeClosing) return null;

  const pct        = storeClosing.projectedAchievementPct;
  const gaugeColor = pct >= 80 ? EMERALD : pct >= 60 ? AMBER : RED;

  return (
    <div
      className="relative overflow-hidden rounded-2xl px-5 py-4 md:px-6 md:py-5 flex flex-wrap items-center gap-5 mb-6"
      style={{
        background: 'oklch(0.13 0.025 210 / 0.95)',
        border: `1px solid ${EMERALD}20`,
        boxShadow: `0 0 0 1px ${EMERALD}08, 0 4px 24px oklch(0 0 0 / 0.25)`,
      }}
    >
      {/* Ambient glow */}
      <div className="absolute inset-0 pointer-events-none" style={{
        background: `radial-gradient(ellipse 40% 100% at 0% 50%, ${EMERALD}10 0%, transparent 60%)`,
      }} />

      {/* Gauge */}
      <div className="relative z-10 shrink-0">
        <RadialGauge pct={pct} color={gaugeColor} size={72} label="META" />
      </div>

      {/* Sales amounts */}
      <div className="relative z-10 shrink-0 flex flex-col gap-1">
        <div>
          <div className="text-[9px] font-black uppercase tracking-[0.3em] mb-0.5" style={{ color: `${EMERALD}70` }}>
            Vendido hasta hoy
          </div>
          <div className="text-xl font-black leading-tight" style={{ color: 'oklch(0.95 0.04 210)' }}>
            {formatCurrency(storeClosing.currentStoreSales)}
          </div>
        </div>
        <div className="h-px w-full" style={{ background: `${EMERALD}15` }} />
        <div>
          <div className="text-[9px] font-black uppercase tracking-[0.3em] mb-0.5" style={{ color: `${CYAN}70` }}>
            Proyección de cierre
          </div>
          <div className="text-base font-black leading-tight" style={{ color: CYAN }}>
            {formatCurrency(storeClosing.projectedStoreSales)}
          </div>
          <div className="text-[10px] mt-0.5" style={{ color: 'var(--t-micro)' }}>
            meta {formatCurrency(storeClosing.storeGoal)}
          </div>
        </div>
      </div>

      {/* Progress bar */}
      <div className="relative z-10 flex-1 min-w-[140px]">
        <div className="h-2 rounded-full overflow-hidden" style={{ background: `${gaugeColor}15` }}>
          <motion.div
            className="h-full rounded-full"
            initial={{ width: 0 }}
            animate={{ width: `${Math.min(pct, 100)}%` }}
            transition={{ duration: 1.1, ease: 'easeOut', delay: 0.2 }}
            style={{ background: `linear-gradient(90deg, ${gaugeColor}, ${CYAN})`, boxShadow: `0 0 8px ${gaugeColor}50` }}
          />
        </div>
      </div>

      {/* Stats */}
      <div className="relative z-10 flex items-center gap-4 shrink-0">
        <div className="flex flex-col items-center gap-0.5">
          <span className="text-xl font-black tabular-nums" style={{ color: storeClosing.advisersAtRisk > 0 ? ORANGE : EMERALD }}>
            {storeClosing.advisersAtRisk}
          </span>
          <span className="text-[8px] font-bold uppercase tracking-wide" style={{ color: 'oklch(1 0 0 / 0.35)' }}>
            En riesgo
          </span>
        </div>
        <div className="w-px h-8" style={{ background: `${EMERALD}20` }} />
        <div className="flex flex-col items-center gap-0.5">
          <span className="text-xl font-black tabular-nums" style={{ color: EMERALD }}>
            {storeClosing.advisersOnTrack}
          </span>
          <span className="text-[8px] font-bold uppercase tracking-wide" style={{ color: 'oklch(1 0 0 / 0.35)' }}>
            En ritmo
          </span>
        </div>
        <div className="w-px h-8" style={{ background: `${EMERALD}20` }} />
        <RiskBadge level={storeClosing.riskLevel} />
      </div>
    </div>
  );
}
