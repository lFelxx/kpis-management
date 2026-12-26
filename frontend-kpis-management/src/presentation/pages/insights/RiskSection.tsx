import { useMemo } from 'react';
import { motion } from 'framer-motion';
import { AdviserProjection, RiskLevel, StoreClosingPrediction } from '../../../core/domain/Prediction/StoreClosingPrediction';
import { formatCurrency, calculateProgressPercentage } from '../../lib/format';
import { EMERALD, CYAN, AMBER, RED, RISK_CONFIG } from './constants';
import { Tooltip } from './shared';

// ── Risk badge ────────────────────────────────────────────────────────────────

export function RiskBadge({ level }: { level: RiskLevel }) {
  const cfg = RISK_CONFIG[level];
  return (
    <span
      className="text-[9px] font-black uppercase tracking-[0.2em] px-2 py-0.5 rounded-full shrink-0"
      style={{ color: cfg.color, background: cfg.bg, border: `1px solid ${cfg.color}30` }}
    >
      {cfg.label}
    </span>
  );
}

// ── Store breakdown: coverage + ranking ───────────────────────────────────────

export function StoreBreakdown({ storeClosing }: { storeClosing: StoreClosingPrediction }) {
  const { adviserProjections, storeGoal, projectedStoreSales } = storeClosing;

  const ranked = useMemo(
    () => [...adviserProjections].sort((a, b) => b.projectedSales - a.projectedSales),
    [adviserProjections],
  );

  const gap          = storeGoal - projectedStoreSales;
  const isAboveGoal  = projectedStoreSales >= storeGoal;
  const gapColor     = isAboveGoal ? EMERALD : gap > storeGoal * 0.25 ? RED : AMBER;
  const coveragePct  = calculateProgressPercentage(projectedStoreSales, storeGoal);

  // Floor scenario: what if every adviser at-risk hits at least 80% of their implied goal
  const floorTotal = ranked.reduce((sum, a) => {
    if (a.projectedAchievementPct >= 80 || a.projectedAchievementPct <= 0) {
      return sum + a.projectedSales;
    }
    const impliedGoal = (a.projectedSales / a.projectedAchievementPct) * 100;
    return sum + impliedGoal * 0.8;
  }, 0);
  const floorPct  = calculateProgressPercentage(floorTotal, storeGoal);
  const floorGap  = storeGoal - floorTotal;
  const floorReachesGoal = floorTotal >= storeGoal;

  return (
    <motion.div
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.4, delay: 0.18 }}
      className="rounded-2xl mb-4"
      style={{ background: 'var(--s-card)', border: '1px solid var(--b-subtle)' }}
    >
      {/* Header */}
      <div className="px-5 py-3 flex items-center justify-between" style={{ borderBottom: '1px solid var(--b-subtle)' }}>
        <div>
          <div className="text-[9px] font-black uppercase tracking-[0.3em]" style={{ color: `${CYAN}70` }}>
            Análisis de tienda
          </div>
          <div className="font-black text-sm" style={{ color: 'var(--t-primary)' }}>
            Cobertura colectiva de meta
          </div>
        </div>
        <div
          className="text-[10px] font-black px-2.5 py-1 rounded-full tabular-nums"
          style={{ color: gapColor, background: `${gapColor}12`, border: `1px solid ${gapColor}25` }}
        >
          {isAboveGoal ? '+' : '-'}{formatCurrency(Math.abs(gap))}
        </div>
      </div>

      <div className="px-5 py-4 space-y-5">

        {/* ── Coverage bars ── */}
        <div className="space-y-3">

          {/* Current trajectory */}
          <div>
            <div className="flex items-center justify-between mb-1.5">
              <span className="text-[8px] font-black uppercase tracking-[0.2em]" style={{ color: 'var(--t-micro)' }}>
                Trayectoria actual
              </span>
              <span className="text-[9px] font-black tabular-nums" style={{ color: gapColor }}>
                {coveragePct.toFixed(1)}% de la meta
              </span>
            </div>
            <div className="relative h-5 rounded-full overflow-hidden flex gap-px" style={{ background: 'var(--s-subtle)' }}>
              {ranked.map((a, i) => {
                const segPct = projectedStoreSales > 0 ? (a.projectedSales / projectedStoreSales) * coveragePct : 0;
                const color  = RISK_CONFIG[a.riskLevel].color;
                return (
                  <motion.div
                    key={a.adviserId}
                    className="h-full relative"
                    title={`${a.adviserName}: ${formatCurrency(a.projectedSales)}`}
                    style={{ background: color, boxShadow: `inset 0 1px 0 ${color}60` }}
                    initial={{ width: 0 }}
                    animate={{ width: `${segPct}%` }}
                    transition={{ duration: 0.9, ease: 'easeOut', delay: 0.1 + i * 0.1 }}
                  />
                );
              })}
              {/* Goal marker at 100% */}
              <div
                className="absolute top-0 bottom-0 w-px pointer-events-none"
                style={{
                  right: 0,
                  background: 'oklch(0.95 0 0 / 0.6)',
                  boxShadow: '0 0 4px oklch(0.95 0 0 / 0.4)',
                }}
              />
            </div>
          </div>

          {/* Floor scenario */}
          <div>
            <div className="flex items-center justify-between mb-1.5">
              <span className="text-[8px] font-black uppercase tracking-[0.2em] flex items-center gap-1" style={{ color: 'var(--t-micro)' }}>
                Si rezagados alcanzan 80%
                <Tooltip text="Escenario conservador: asesores por debajo del 80% de cumplimiento asumen exactamente ese umbral. Los que ya superan el 80% mantienen su proyección actual." />
              </span>
              <span
                className="text-[9px] font-black tabular-nums"
                style={{ color: floorReachesGoal ? EMERALD : AMBER }}
              >
                {floorPct.toFixed(1)}% de la meta
              </span>
            </div>
            <div className="relative h-2 rounded-full overflow-hidden" style={{ background: 'var(--s-subtle)' }}>
              <motion.div
                className="h-full rounded-full"
                initial={{ width: 0 }}
                animate={{ width: `${floorPct}%` }}
                transition={{ duration: 1.0, ease: 'easeOut', delay: 0.5 }}
                style={{
                  background: floorReachesGoal
                    ? `linear-gradient(90deg, ${EMERALD}80, ${CYAN}80)`
                    : `linear-gradient(90deg, ${AMBER}80, ${AMBER}50)`,
                  boxShadow: floorReachesGoal ? `0 0 6px ${EMERALD}40` : 'none',
                }}
              />
            </div>
            <div className="mt-1 text-[8px]" style={{ color: 'var(--t-micro)' }}>
              {floorReachesGoal
                ? `Excedente mínimo: +${formatCurrency(Math.abs(floorGap))}`
                : `Aún faltarían: ${formatCurrency(Math.abs(floorGap))}`}
            </div>
          </div>

          {/* Legend */}
          <div className="flex flex-wrap gap-3">
            {ranked.map((a) => {
              const color = RISK_CONFIG[a.riskLevel].color;
              return (
                <div key={a.adviserId} className="flex items-center gap-1">
                  <div className="w-2 h-2 rounded-sm shrink-0" style={{ background: color }} />
                  <span className="text-[8px] font-bold" style={{ color: 'var(--t-muted)' }}>
                    {a.adviserName.split(' ')[0]}
                  </span>
                </div>
              );
            })}
            <div className="flex items-center gap-1 ml-auto">
              <div className="w-4 h-px" style={{ background: 'oklch(0.85 0 0 / 0.6)' }} />
              <span className="text-[8px] font-bold" style={{ color: 'var(--t-micro)' }}>Meta</span>
            </div>
          </div>
        </div>

      </div>
    </motion.div>
  );
}


// ── Adviser row ───────────────────────────────────────────────────────────────

export function AdviserRow({
  adviser, isSelected, onClick,
}: { adviser: AdviserProjection; isSelected: boolean; onClick: () => void }) {
  const cfg = RISK_CONFIG[adviser.riskLevel];
  const pct = adviser.projectedAchievementPct;

  return (
    <motion.button
      onClick={onClick}
      whileHover={{ x: 2 }}
      className="w-full text-left flex items-center gap-3 px-3 py-3 rounded-xl cursor-pointer"
      style={{
        background: isSelected ? `${EMERALD}0d` : 'transparent',
        border: `1px solid ${isSelected ? `${EMERALD}35` : 'transparent'}`,
        transition: 'background 0.2s, border-color 0.2s',
      }}
    >
      {/* Color strip */}
      <div className="w-1 self-stretch rounded-full shrink-0"
        style={{ background: cfg.color, boxShadow: `0 0 6px ${cfg.color}50` }} />

      {/* Name + bars */}
      <div className="flex-1 min-w-0">
        <div className="flex items-center gap-2 mb-1.5">
          <span className="font-bold text-sm truncate" style={{ color: 'var(--t-primary)' }}>
            {adviser.adviserName}
          </span>
          <RiskBadge level={adviser.riskLevel} />
        </div>
        {/* Achievement bar */}
        <div className="flex items-center gap-1.5 mb-1">
          <div className="flex-1 h-1.5 rounded-full overflow-hidden" style={{ background: `${cfg.color}15` }}>
            <motion.div
              className="h-full rounded-full"
              initial={{ width: 0 }}
              animate={{ width: `${Math.min(pct, 100)}%` }}
              transition={{ duration: 0.8, ease: 'easeOut' }}
              style={{ background: cfg.color }}
            />
          </div>
          <span className="text-[9px] font-black tabular-nums w-7 text-right" style={{ color: cfg.color }}>
            {pct.toFixed(0)}%
          </span>
        </div>
      </div>

      {/* Projected amount */}
      <div className="text-right shrink-0">
        <div className="text-xs font-black" style={{ color: 'var(--t-primary)' }}>
          {formatCurrency(adviser.projectedSales)}
        </div>
        <div className="text-[9px]" style={{ color: 'var(--t-micro)' }}>proyectado</div>
      </div>

      <svg width="10" height="10" viewBox="0 0 10 10" fill="none" aria-hidden="true"
        style={{ color: isSelected ? EMERALD : 'var(--t-micro)', flexShrink: 0 }}>
        <path d="M3 1.5l4 3.5-4 3.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    </motion.button>
  );
}
