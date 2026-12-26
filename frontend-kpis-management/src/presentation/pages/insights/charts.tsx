import { motion } from 'framer-motion';
import { formatCurrency } from '../../lib/format';
import { toDayEs, EMERALD, CYAN, AMBER, RED } from './constants';

// ── SVG: Day bar chart ────────────────────────────────────────────────────────

export const LOW_SAMPLE_THRESHOLD = 4;

export const BAR_CHART_H = 64;
export const BAR_MAX_H   = 44; // espacio para la barra; los ~20px restantes son para el label de valor

export function DayBarChart({
  days, bestDay, worstDay,
}: {
  days: { dayName: string; relativeStrength: number; avgSales: number; sampleCount: number }[];
  bestDay: string;
  worstDay: string;
}) {
  if (!days.length) return null;
  const maxStr = Math.max(...days.map(d => d.relativeStrength), 0.01);

  const baseColorFor = (d: typeof days[0]): string =>
    d.dayName?.toLowerCase() === bestDay?.toLowerCase()  ? EMERALD :
    d.dayName?.toLowerCase() === worstDay?.toLowerCase() ? RED      : CYAN;

  return (
    <div className="w-full">
      {/* Área del gráfico: altura fija, barras pegadas al fondo */}
      <div className="flex items-end gap-1" style={{ height: BAR_CHART_H }}>
        {days.map((d, i) => {
          const base        = baseColorFor(d);
          const isLowSample = d.sampleCount < LOW_SAMPLE_THRESHOLD;
          const isBest      = base === EMERALD;
          const isWorst     = base === RED;
          const barH        = Math.max((d.relativeStrength / maxStr) * BAR_MAX_H, 4);
          // base siempre es hex de 6 dígitos — appending 2 dígitos de alpha es siempre válido
          const barColor    = isLowSample ? `${base}50` : isBest || isWorst ? base : `${base}90`;
          const labelColor  = `${base}90`;

          return (
            <div key={i} className="flex-1 flex flex-col items-center justify-end h-full">
              <div className="text-[8px] font-black tabular-nums mb-1" style={{ color: labelColor }}>
                {(d.relativeStrength * 100).toFixed(0)}
              </div>
              <motion.div
                className="w-full rounded-t-md"
                style={{
                  background: barColor,
                  boxShadow: (isBest || isWorst) && !isLowSample ? `0 0 8px ${base}60` : 'none',
                }}
                initial={{ height: 0 }}
                animate={{ height: barH }}
                transition={{ duration: 0.7, ease: 'easeOut', delay: i * 0.07 }}
              />
            </div>
          );
        })}
      </div>

      {/* Etiquetas de día y muestra — fuera del área del gráfico */}
      <div className="flex gap-1 mt-1">
        {days.map((d, i) => {
          const base        = baseColorFor(d);
          const isLowSample = d.sampleCount < LOW_SAMPLE_THRESHOLD;
          return (
            <div key={i} className="flex-1 flex flex-col items-center gap-0.5">
              <span className="text-[9px] font-black" style={{ color: `${base}90` }}>
                {toDayEs(d.dayName)}
              </span>
              {isLowSample && (
                <span className="text-[7px] tabular-nums" style={{ color: `${AMBER}80` }} title={`Solo ${d.sampleCount} muestra${d.sampleCount !== 1 ? 's' : ''}`}>
                  {d.sampleCount}×
                </span>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}

// ── SVG: Week bars ────────────────────────────────────────────────────────────

export function WeekBars({ weeks, bestWeek }: { weeks: { weekOfMonth: number; relativeStrength: number; avgSales: number; sampleCount: number }[]; bestWeek: number }) {
  if (!weeks.length) return null;
  const maxStr = Math.max(...weeks.map(w => w.relativeStrength), 0.01);

  return (
    <div className="space-y-1.5">
      {weeks.map((w, i) => {
        const isBest      = w.weekOfMonth === bestWeek;
        const isLowSample = w.sampleCount < LOW_SAMPLE_THRESHOLD;
        const color       = isBest ? EMERALD : `${CYAN}70`;
        const pct         = (w.relativeStrength / maxStr) * 100;
        return (
          <div key={i} className="flex items-center gap-2">
            <span className="text-[9px] font-black w-14 shrink-0" style={{ color: 'var(--t-muted)' }}>
              Sem. {w.weekOfMonth}
            </span>
            <div className="flex-1 h-2 rounded-full overflow-hidden" style={{ background: `${color}15` }}>
              <motion.div
                className="h-full rounded-full"
                initial={{ width: 0 }}
                animate={{ width: `${pct}%` }}
                transition={{ duration: 0.7, ease: 'easeOut', delay: i * 0.1 }}
                style={{
                  background: isLowSample ? `${color}50` : color,
                  boxShadow: isBest && !isLowSample ? `0 0 6px ${color}50` : 'none',
                }}
              />
            </div>
            <span className="text-[10px] font-black tabular-nums w-10 text-right shrink-0" style={{ color: isLowSample ? `${color}60` : color }}>
              {formatCurrency(w.avgSales).replace('$ ', '$')}
            </span>
            {isLowSample && (
              <span className="text-[7px] tabular-nums shrink-0" style={{ color: `${AMBER}80` }} title={`Solo ${w.sampleCount} muestra${w.sampleCount !== 1 ? 's' : ''}`}>
                {w.sampleCount}×
              </span>
            )}
          </div>
        );
      })}
    </div>
  );
}

// ── Daily bar chart (full width) ──────────────────────────────────────────────

export function DailyBarChart({
  dailySales, historicalDailyRate, daysInMonth, adviserName, color,
}: {
  dailySales: { day: number; amount: number }[];
  historicalDailyRate: number;
  daysInMonth: number;
  adviserName: string;
  color: string;
}) {
  const salesMap = new Map(dailySales.map(d => [d.day, d.amount]));
  const days = Array.from({ length: daysInMonth }, (_, i) => i + 1);
  const maxVal = Math.max(historicalDailyRate * 1.6, ...dailySales.map(d => d.amount), 1);

  return (
    <div className="rounded-2xl overflow-hidden" style={{ background: 'var(--s-card)', border: '1px solid var(--b-subtle)' }}>
      {/* Header */}
      <div className="px-5 py-3 flex items-center justify-between" style={{ borderBottom: '1px solid var(--b-subtle)' }}>
        <div>
          <div className="text-[9px] font-black uppercase tracking-[0.3em]" style={{ color: `${color}70` }}>
            Ventas diarias del mes
          </div>
          <div className="font-black text-sm" style={{ color: 'var(--t-primary)' }}>{adviserName}</div>
        </div>
        <div className="flex items-center gap-4 text-[9px] font-bold">
          <span className="flex items-center gap-1.5">
            <span className="inline-block w-3 h-3 rounded-sm" style={{ background: color }} />
            Venta real
          </span>
          <span className="flex items-center gap-1.5" style={{ color: 'var(--t-muted)' }}>
            <span className="inline-block w-6 h-0.5 rounded" style={{ background: AMBER }} />
            Prom. histórico ({formatCurrency(historicalDailyRate)}/día)
          </span>
        </div>
      </div>

      {/* Chart */}
      <div className="px-5 py-4">
        <div className="relative" style={{ height: 140 }}>
          {/* Average line */}
          <div
            className="absolute left-0 right-0 border-t border-dashed pointer-events-none z-10"
            style={{
              top: `${100 - (historicalDailyRate / maxVal) * 100}%`,
              borderColor: `${AMBER}60`,
            }}
          />

          {/* Bars */}
          <div className="absolute inset-0 flex items-end gap-px">
            {days.map((day) => {
              const amount   = salesMap.get(day) ?? null;
              const hasData  = amount !== null;
              const barH     = hasData ? Math.max((amount! / maxVal) * 100, 2) : 0;
              const aboveAvg = hasData && amount! >= historicalDailyRate * 0.9;
              const baseColor  = !hasData ? 'transparent' : aboveAvg ? color : RED;
              const barGradient = hasData
                ? `linear-gradient(to bottom, ${baseColor}cc 0%, ${baseColor}00 100%)`
                : 'transparent';
              const topLine     = hasData ? `2px solid ${baseColor}${aboveAvg ? 'dd' : '90'}` : 'none';

              return (
                <div key={day} className="flex-1 flex flex-col items-center justify-end h-full group relative">
                  {/* Tooltip on hover */}
                  {hasData && (
                    <div
                      className="absolute bottom-full mb-1 left-1/2 -translate-x-1/2 px-2 py-1 rounded-lg text-[8px] font-black whitespace-nowrap pointer-events-none opacity-0 group-hover:opacity-100 transition-opacity z-20"
                      style={{ background: 'oklch(0.12 0.02 220 / 0.95)', color: 'oklch(0.9 0.01 220)', border: '1px solid oklch(1 0 0 / 0.1)' }}
                    >
                      Día {day}: {formatCurrency(amount!)}
                    </div>
                  )}

                  <motion.div
                    className="w-full"
                    style={{
                      background:  barGradient,
                      borderTop:   topLine,
                      boxShadow:   aboveAvg && hasData ? `0 0 6px ${color}30` : 'none',
                    }}
                    initial={{ height: 0 }}
                    animate={{ height: `${barH}%` }}
                    transition={{ duration: 0.5, ease: 'easeOut', delay: day * 0.015 }}
                  />
                </div>
              );
            })}
          </div>
        </div>

        {/* X axis labels */}
        <div className="flex mt-1.5 gap-px">
          {days.map((day) => (
            <div key={day} className="flex-1 text-center">
              {(day === 1 || day % 5 === 0 || day === daysInMonth) && (
                <span className="text-[7px] font-bold" style={{ color: 'var(--t-micro)' }}>{day}</span>
              )}
            </div>
          ))}
        </div>

        {/* Legend */}
        <div className="flex items-center gap-4 mt-3 text-[8px]" style={{ color: 'var(--t-micro)' }}>
          <span className="flex items-center gap-1">
            <span className="inline-block w-2 h-2 rounded-sm" style={{ background: color }} />
            Por encima del promedio
          </span>
          <span className="flex items-center gap-1">
            <span className="inline-block w-2 h-2 rounded-sm" style={{ background: `${RED}90` }} />
            Por debajo del promedio
          </span>
          <span className="flex items-center gap-1">
            Sin datos registrados
          </span>
        </div>
      </div>
    </div>
  );
}
