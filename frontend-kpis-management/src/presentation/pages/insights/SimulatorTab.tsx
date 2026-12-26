import { useEffect, useState } from 'react';
import { motion } from 'framer-motion';
import { useAdviserInsights } from '../../hooks/useAdviserInsights';
import { formatCurrency } from '../../lib/format';
import { EMERALD, CYAN, AMBER, RED } from './constants';
import { TabSkeleton, TabEmpty } from './shared';

// ── Simulator tab ─────────────────────────────────────────────────────────────

export function SimulatorTab({ detail }: { detail: ReturnType<typeof useAdviserInsights> }) {
  const closing = detail.closing;

  const historicalRate = closing?.historicalDailyRate ?? 0;
  const currentSales   = closing?.currentSales ?? 0;
  const daysRemaining  = closing?.daysRemaining ?? 0;
  const fullMonthGoal  = closing?.fullMonthGoal ?? 0;

  const [dailyRate, setDailyRate] = useState<number>(historicalRate);

  useEffect(() => {
    if (historicalRate > 0) setDailyRate(historicalRate);
  }, [historicalRate]);

  if (detail.loadingClosing) return <TabSkeleton />;
  if (!closing || fullMonthGoal === 0 || daysRemaining === 0) {
    return <TabEmpty label="Se necesitan ventas y meta para simular" />;
  }

  const sliderMax     = Math.max(historicalRate * 3, dailyRate * 1.5, 1);
  const simProjected  = currentSales + dailyRate * daysRemaining;
  const simPct        = fullMonthGoal > 0 ? (simProjected / fullMonthGoal) * 100 : 0;
  const simColor      = simPct >= 100 ? EMERALD : simPct >= 80 ? CYAN : simPct >= 70 ? AMBER : RED;
  const salesNeeded   = Math.max(0, fullMonthGoal * 0.8 - currentSales);
  const daysToReach80 = dailyRate > 0 ? Math.ceil(salesNeeded / dailyRate) : null;

  const paceVsHistorical = historicalRate > 0 ? dailyRate / historicalRate : 1;

  return (
    <div className="space-y-5">
      {/* Result hero */}
      <div
        className="rounded-2xl px-4 py-4 text-center"
        style={{ background: `${simColor}0a`, border: `1px solid ${simColor}20` }}
      >
        <div className="text-[9px] font-black uppercase tracking-[0.3em] mb-1" style={{ color: `${simColor}70` }}>
          Cierre proyectado
        </div>
        <motion.div
          key={simPct.toFixed(0)}
          initial={{ scale: 0.9, opacity: 0.5 }}
          animate={{ scale: 1, opacity: 1 }}
          transition={{ duration: 0.2 }}
          className="text-3xl font-black tabular-nums"
          style={{ color: simColor }}
        >
          {simPct.toFixed(1)}%
        </motion.div>
        <div className="text-[10px] mt-1 font-bold" style={{ color: 'var(--t-muted)' }}>
          {formatCurrency(simProjected)} de {formatCurrency(fullMonthGoal)}
        </div>
      </div>

      {/* Slider */}
      <div>
        <div className="flex items-center justify-between mb-2">
          <span className="text-[9px] font-black uppercase tracking-[0.2em]" style={{ color: 'var(--t-micro)' }}>
            Ventas diarias
          </span>
          <span className="text-[11px] font-black tabular-nums" style={{ color: simColor }}>
            {formatCurrency(dailyRate)}/día
          </span>
        </div>
        <input
          type="range"
          min={0}
          max={sliderMax}
          step={sliderMax / 200}
          value={dailyRate}
          onChange={e => setDailyRate(Number(e.target.value))}
          className="w-full h-1.5 rounded-full appearance-none cursor-pointer"
          style={{
            background: `linear-gradient(to right, ${simColor} ${(dailyRate / sliderMax) * 100}%, var(--s-subtle) 0%)`,
            accentColor: simColor,
          }}
        />
        <div className="flex justify-between mt-1">
          <span className="text-[8px]" style={{ color: 'var(--t-micro)' }}>$0</span>
          <span className="text-[8px]" style={{ color: 'var(--t-micro)' }}>{formatCurrency(sliderMax)}</span>
        </div>
      </div>

      {/* Stats row */}
      <div className="grid grid-cols-2 gap-2">
        <div className="rounded-xl px-3 py-2.5" style={{ background: 'var(--s-subtle)' }}>
          <div className="text-[8px] font-black uppercase tracking-wide mb-0.5" style={{ color: 'var(--t-micro)' }}>
            vs. ritmo histórico
          </div>
          <div className="text-sm font-black" style={{ color: paceVsHistorical >= 1 ? EMERALD : AMBER }}>
            {paceVsHistorical.toFixed(2)}×
          </div>
        </div>
        <div className="rounded-xl px-3 py-2.5" style={{ background: 'var(--s-subtle)' }}>
          <div className="text-[8px] font-black uppercase tracking-wide mb-0.5" style={{ color: 'var(--t-micro)' }}>
            Días para llegar al 80%
          </div>
          <div className="text-sm font-black" style={{ color: daysToReach80 !== null && daysToReach80 <= daysRemaining ? EMERALD : RED }}>
            {daysToReach80 === null ? '∞' : daysToReach80 > daysRemaining ? `>${daysRemaining}` : daysToReach80}
          </div>
        </div>
      </div>

      {/* Threshold markers */}
      <div className="space-y-1.5">
        {[
          { label: 'Meta completa (100%)', val: fullMonthGoal,        color: EMERALD },
          { label: 'Mínimo aceptable (80%)', val: fullMonthGoal * 0.8, color: AMBER  },
          { label: 'Ritmo histórico',        val: historicalRate,      color: CYAN, isRate: true },
        ].map(({ label, val, color, isRate }) => {
          const rateForThis = isRate ? val : fullMonthGoal > 0 && daysRemaining > 0
            ? Math.max(0, val - currentSales) / daysRemaining
            : 0;
          const active = isRate
            ? Math.abs(dailyRate - val) < sliderMax * 0.02
            : Math.abs(dailyRate - rateForThis) < sliderMax * 0.02;
          return (
            <button
              key={label}
              onClick={() => setDailyRate(isRate ? val : rateForThis)}
              className="w-full flex items-center justify-between px-3 py-1.5 rounded-lg cursor-pointer transition-all duration-200 text-left"
              style={{
                background: active ? `${color}12` : 'transparent',
                border: `1px solid ${active ? `${color}30` : 'transparent'}`,
              }}
            >
              <span className="text-[9px] font-bold" style={{ color: active ? color : 'var(--t-muted)' }}>{label}</span>
              <span className="text-[9px] font-black tabular-nums" style={{ color }}>
                {formatCurrency(isRate ? val : rateForThis)}/día
              </span>
            </button>
          );
        })}
      </div>
    </div>
  );
}
