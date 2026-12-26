import { motion } from 'framer-motion';
import { FaExclamationTriangle } from 'react-icons/fa';
import { useAdviserInsights } from '../../hooks/useAdviserInsights';
import { formatCurrency } from '../../lib/format';
import { toDayEs, EMERALD, CYAN, AMBER, RED } from './constants';
import { Tooltip, StatChip, TabSkeleton, TabEmpty } from './shared';
import { DayBarChart, WeekBars } from './charts';

// ── Tab: Patterns ─────────────────────────────────────────────────────────────

export function PatternsTab({ detail, starProductSku, starProductQty }: { detail: ReturnType<typeof useAdviserInsights>; starProductSku?: string | null; starProductQty?: number | null }) {
  if (detail.loadingPatterns) return <TabSkeleton />;
  if (!detail.patterns) return <TabEmpty label="No hay patrones disponibles" />;

  const p = detail.patterns;

  return (
    <div className="space-y-5">
      {/* Summary chips */}
      <div className="grid grid-cols-2 gap-2">
        <StatChip label="Mejor día"    value={toDayEs(p.bestDayOfWeek)}         color={EMERALD} />
        <StatChip label="Peor día"     value={toDayEs(p.worstDayOfWeek)}        color={RED}     />
        <StatChip label="Mejor semana" value={`Semana ${p.bestWeekOfMonth}`}    color={CYAN}    />
        <StatChip label="Prom. diario" value={formatCurrency(p.overallDailyAvg)} color={AMBER}  />
      </div>

      {/* Star product */}
      {starProductSku && (
        <motion.div
          initial={{ opacity: 0, scale: 0.96 }}
          animate={{ opacity: 1, scale: 1 }}
          transition={{ duration: 0.4 }}
          className="relative overflow-hidden rounded-2xl p-4"
          style={{
            background: 'linear-gradient(120deg, #051a10 0%, #04120b 55%, #0d0d0d 100%)',
            border: `1px solid ${EMERALD}40`,
            boxShadow: `0 0 0 1px ${EMERALD}06, inset 0 1px 0 ${EMERALD}20`,
          }}
        >
          {/* Top glow */}
          <div className="absolute inset-0 pointer-events-none" style={{
            background: `radial-gradient(ellipse 80% 55% at 50% -15%, ${EMERALD}14 0%, transparent 70%)`,
          }} />
          <div className="absolute top-0 inset-x-0 h-px" style={{
            background: `linear-gradient(90deg, transparent 10%, ${EMERALD}50 50%, transparent 90%)`,
          }} />

          <div className="relative z-10 flex items-center gap-3">
            {/* Star icon */}
            <motion.div
              animate={{ rotate: [0, 12, -12, 6, -6, 0] }}
              transition={{ duration: 5, repeat: Infinity, ease: 'easeInOut', repeatDelay: 3 }}
              className="shrink-0 w-10 h-10 rounded-xl flex items-center justify-center"
              style={{
                background: `linear-gradient(135deg, ${EMERALD}22, ${EMERALD}08)`,
                border: `1px solid ${EMERALD}45`,
                boxShadow: `0 0 12px ${EMERALD}30`,
              }}
            >
              <svg width="19" height="19" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                <path
                  d="M12 2.5l2.6 5.3 5.9.85-4.25 4.15 1 5.87L12 15.8l-5.25 2.77 1-5.87L3.5 8.65l5.9-.85z"
                  fill={EMERALD} stroke={EMERALD} strokeWidth="0.6" strokeLinejoin="round"
                />
              </svg>
            </motion.div>

            {/* Content */}
            <div className="flex-1 min-w-0">
              <div className="text-[8px] font-black uppercase tracking-[0.3em] mb-1" style={{ color: `${EMERALD}70` }}>
                Producto estrella del mes
              </div>
              <div
                className="font-mono text-base font-black leading-tight"
                style={{ color: EMERALD, textShadow: `0 0 18px ${EMERALD}50` }}
              >
                {starProductSku}
              </div>
              {starProductQty != null && (
                <div className="text-[9px] font-bold mt-0.5" style={{ color: `${EMERALD}80` }}>
                  {starProductQty} uds. vendidas
                </div>
              )}
            </div>
          </div>
        </motion.div>
      )}

      {/* Day bar chart */}
      {p.dailyPattern.length > 0 && (
        <div>
          <div className="text-[9px] font-black uppercase tracking-[0.25em] mb-3 flex items-center" style={{ color: 'var(--t-micro)' }}>
            Fuerza relativa por día
            <Tooltip text="Qué tan productivo es cada día de la semana comparado con el promedio. 100 = promedio normal. Por encima = días fuertes, por debajo = días débiles." />
          </div>
          <DayBarChart
            days={p.dailyPattern.map(d => ({ dayName: d.dayName, relativeStrength: d.relativeStrength, avgSales: d.avgSales, sampleCount: d.sampleCount }))}
            bestDay={p.bestDayOfWeek}
            worstDay={p.worstDayOfWeek}
          />
        </div>
      )}

      {/* Week bars */}
      {p.weeklyPattern.length > 0 && (
        <div>
          <div className="text-[9px] font-black uppercase tracking-[0.25em] mb-2 flex items-center" style={{ color: 'var(--t-micro)' }}>
            Rendimiento por semana del mes
            <Tooltip text="Promedio de ventas por semana del mes según el historial. Útil para anticipar en qué semana suele rendir más el asesor." />
          </div>
          <WeekBars
            weeks={p.weeklyPattern.map(w => ({ weekOfMonth: w.weekOfMonth, relativeStrength: w.relativeStrength, avgSales: w.avgSales, sampleCount: w.sampleCount }))}
            bestWeek={p.bestWeekOfMonth}
          />
        </div>
      )}

      {!p.isReliable && (
        <div className="flex items-center gap-2 px-3 py-2 rounded-xl text-[10px] font-bold"
          style={{ background: `${AMBER}10`, color: AMBER, border: `1px solid ${AMBER}20` }}>
          <FaExclamationTriangle size={10} />
          {p.dataMonthsUsed} mes{p.dataMonthsUsed !== 1 ? 'es' : ''} de datos — patrón no confiable aún
        </div>
      )}
    </div>
  );
}
