import { motion, AnimatePresence } from 'framer-motion';
import { useAdviserInsights } from '../../hooks/useAdviserInsights';
import { RiskLevel } from '../../../core/domain/Prediction/StoreClosingPrediction';
import { formatCurrency } from '../../lib/format';
import { buildAdviserPlan, PlanIconType } from './buildAdviserPlan';
import { EMERALD, CYAN, AMBER, RED, DAY_NAMES_EN, RISK_CONFIG } from './constants';
import { Tooltip, RadarIdle } from './shared';

// ── Plan: sprint calendar ─────────────────────────────────────────────────────

export function SprintCalendar({
  daysInMonth, currentDay, patterns,
}: {
  daysInMonth: number;
  currentDay:  number;
  patterns:    ReturnType<typeof useAdviserInsights>['patterns'];
}) {
  const strengthByDay: Record<string, number> = {};
  if (patterns) {
    for (const d of patterns.dailyPattern) {
      strengthByDay[d.dayName.toLowerCase()] = d.relativeStrength;
    }
  }

  const now       = new Date();
  const year      = now.getFullYear();
  const month     = now.getMonth();
  const firstDow  = new Date(year, month, 1).getDay(); // 0=Sun

  const cells: (number | null)[] = [
    ...Array(firstDow).fill(null),
    ...Array.from({ length: daysInMonth }, (_, i) => i + 1),
  ];

  const colorForDay = (day: number): { bg: string; noData: boolean } => {
    const dow  = new Date(year, month, day).getDay();
    const name = DAY_NAMES_EN[dow];
    const str  = strengthByDay[name];
    if (str === undefined) return { bg: 'transparent', noData: true };
    if (str >= 1.3) return { bg: `${EMERALD}60`, noData: false };
    if (str >= 1.1) return { bg: `${CYAN}50`,    noData: false };
    if (str >= 0.9) return { bg: `${AMBER}30`,   noData: false };
    return { bg: `${RED}40`, noData: false };
  };

  const DOW_LABELS = ['D','L','M','X','J','V','S'];

  return (
    <div>
      {/* Day labels */}
      <div className="grid grid-cols-7 mb-1">
        {DOW_LABELS.map(l => (
          <div key={l} className="text-center text-[7px] font-black" style={{ color: 'var(--t-micro)' }}>{l}</div>
        ))}
      </div>

      {/* Day cells */}
      <div className="grid grid-cols-7 gap-0.5">
        {cells.map((day, i) => {
          if (!day) return <div key={`e-${i}`} />;
          const isPast    = day < currentDay;
          const isToday   = day === currentDay;
          const isFuture  = day > currentDay;
          const dayStyle  = isFuture ? colorForDay(day) : null;
          const bg        = isFuture ? (dayStyle!.noData ? 'transparent' : dayStyle!.bg) : isPast ? `${EMERALD}18` : `${EMERALD}40`;
          const border    = isToday
            ? `1px solid ${EMERALD}`
            : isFuture && dayStyle?.noData
            ? '1px dashed var(--b-subtle)'
            : '1px solid transparent';
          return (
            <motion.div
              key={day}
              initial={isFuture ? { opacity: 0, scale: 0.8 } : {}}
              animate={{ opacity: 1, scale: 1 }}
              transition={{ duration: 0.3, delay: isFuture ? (day - currentDay) * 0.02 : 0 }}
              className="aspect-square rounded flex items-center justify-center"
              style={{ background: bg, border, opacity: isPast ? 0.35 : 1 }}
            >
              <span
                className="text-[8px] font-black tabular-nums"
                style={{ color: isToday ? EMERALD : isFuture && dayStyle?.noData ? 'var(--t-micro)' : isFuture ? 'var(--t-secondary)' : 'var(--t-micro)' }}
              >
                {day}
              </span>
            </motion.div>
          );
        })}
      </div>

      {/* Legend */}
      <div className="flex items-center gap-3 mt-2 flex-wrap">
        {[
          { color: `${EMERALD}60`, label: 'Día fuerte', dashed: false },
          { color: `${CYAN}50`,    label: 'Buen día',   dashed: false },
          { color: `${AMBER}30`,   label: 'Normal',     dashed: false },
          { color: `${RED}40`,     label: 'Día débil',  dashed: false },
          { color: 'transparent',  label: 'Sin datos',  dashed: true  },
        ].map(({ color, label, dashed }) => (
          <div key={label} className="flex items-center gap-1">
            <div
              className="w-2 h-2 rounded-sm"
              style={{
                background: color,
                border: dashed ? '1px dashed var(--b-subtle)' : 'none',
              }}
            />
            <span className="text-[7px] font-bold" style={{ color: 'var(--t-micro)' }}>{label}</span>
          </div>
        ))}
      </div>
    </div>
  );
}

// ── Plan: recovery trajectory ─────────────────────────────────────────────────

export function RecoveryTrajectory({
  closing,
}: {
  closing: NonNullable<ReturnType<typeof useAdviserInsights>['closing']>;
}) {
  const { currentSales, fullMonthGoal, daysRemaining, historicalDailyRate } = closing;
  const gap80        = Math.max(0, fullMonthGoal * 0.8 - currentSales);
  const dailyNeeded  = daysRemaining > 0 ? gap80 / daysRemaining : 0;

  const scenarios = [
    { label: 'Necesario',  rate: dailyNeeded,             color: AMBER  },
    { label: 'Histórico',  rate: historicalDailyRate,      color: CYAN   },
    { label: 'Meta 100%',  rate: daysRemaining > 0 ? Math.max(0, fullMonthGoal - currentSales) / daysRemaining : 0, color: EMERALD },
  ].filter(s => s.rate > 0);

  if (daysRemaining <= 0 || fullMonthGoal <= 0) return null;

  // Build trajectory points for each scenario (currentDay → daysInMonth)
  const points    = Array.from({ length: daysRemaining + 1 }, (_, i) => i);
  const AXIS_W    = 28; // left margin for Y labels
  const W         = 260;
  const H         = 120;
  const maxPct    = 115;
  const currentPct = (currentSales / fullMonthGoal) * 100;

  const toX = (i: number) => AXIS_W + (i / daysRemaining) * (W - AXIS_W);
  const toY = (pct: number) => H - (Math.min(Math.max(pct, 0), maxPct) / maxPct) * H;

  const pathFor = (rate: number) =>
    points.map((i, idx) => {
      const pct = ((currentSales + rate * i) / fullMonthGoal) * 100;
      return `${idx === 0 ? 'M' : 'L'} ${toX(idx).toFixed(1)} ${toY(pct).toFixed(1)}`;
    }).join(' ');

  const yLabels = [0, 40, 80, 100];

  return (
    <div>
      <svg width="100%" viewBox={`0 0 ${W} ${H + 6}`} style={{ display: 'block', overflow: 'visible' }}>
        {/* Y-axis grid lines + labels */}
        {yLabels.map(pct => (
          <g key={pct}>
            <line
              x1={AXIS_W} y1={toY(pct)} x2={W} y2={toY(pct)}
              stroke="oklch(1 0 0 / 0.06)" strokeWidth="1"
            />
            <text
              x={AXIS_W - 4} y={toY(pct) + 3.5}
              textAnchor="end" fontSize="7" fontWeight="700"
              fill="oklch(0.7 0 0 / 0.5)" fontFamily="ui-monospace, monospace"
            >
              {pct}%
            </text>
          </g>
        ))}

        {/* Reference lines at 80% and 100% */}
        <line x1={AXIS_W} y1={toY(80)}  x2={W} y2={toY(80)}  stroke={`${AMBER}60`}   strokeWidth="1" strokeDasharray="4 3" />
        <line x1={AXIS_W} y1={toY(100)} x2={W} y2={toY(100)} stroke={`${EMERALD}60`} strokeWidth="1" strokeDasharray="4 3" />

        {/* Scenario paths */}
        {scenarios.map((s, i) => (
          <motion.path
            key={s.label}
            d={pathFor(s.rate)}
            fill="none"
            stroke={s.color}
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
            style={{ filter: `drop-shadow(0 0 3px ${s.color}60)` }}
            initial={{ pathLength: 0, opacity: 0 }}
            animate={{ pathLength: 1, opacity: 1 }}
            transition={{ duration: 1.1, ease: 'easeOut', delay: 0.2 + i * 0.15 }}
          />
        ))}

        {/* Current position dot */}
        <circle
          cx={toX(0)} cy={toY(currentPct)} r="4" fill={EMERALD}
          style={{ filter: `drop-shadow(0 0 4px ${EMERALD})` }}
        />
      </svg>

      {/* X-axis labels */}
      <div className="flex justify-between mt-1 text-[8px] font-bold" style={{ color: 'var(--t-micro)', paddingLeft: AXIS_W }}>
        <span>Hoy</span>
        <span>Fin de mes</span>
      </div>

      {/* Legend with end % */}
      <div className="flex flex-wrap gap-x-4 gap-y-1 mt-3">
        {scenarios.map(s => {
          const endPct = Math.min(((currentSales + s.rate * daysRemaining) / fullMonthGoal) * 100, 115);
          return (
            <div key={s.label} className="flex items-center gap-1.5">
              <div className="w-5 h-0.5 rounded-full" style={{ background: s.color }} />
              <span className="text-[8px] font-bold" style={{ color: 'var(--t-muted)' }}>
                {s.label} · {formatCurrency(s.rate)}/día
              </span>
              <span className="text-[8px] font-black tabular-nums" style={{ color: s.color }}>
                → {endPct.toFixed(0)}%
              </span>
            </div>
          );
        })}
      </div>
    </div>
  );
}

// ── Plan: icon ────────────────────────────────────────────────────────────────

export function PlanIcon({ type, size = 13, color }: { type: PlanIconType; size?: number; color: string }) {
  return (
    <svg width={size} height={size} viewBox="0 0 16 16" fill="none"
      stroke={color} strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round"
      style={{ flexShrink: 0 }}
    >
      {type === 'target'     && <><circle cx="8" cy="8" r="6"/><circle cx="8" cy="8" r="2"/><line x1="8" y1="2" x2="8" y2="4"/><line x1="8" y1="12" x2="8" y2="14"/><line x1="2" y1="8" x2="4" y2="8"/><line x1="12" y1="8" x2="14" y2="8"/></>}
      {type === 'clock'      && <><circle cx="8" cy="8" r="6"/><polyline points="8,5 8,8 10.5,10.5"/></>}
      {type === 'bolt'       && <polyline points="10,2 5,9 8.5,9 6,14 13,7 9.5,7 10,2"/>}
      {type === 'calendar'   && <><rect x="2" y="4" width="12" height="10" rx="1.5"/><line x1="2" y1="8" x2="14" y2="8"/><line x1="5" y1="2" x2="5" y2="5"/><line x1="11" y1="2" x2="11" y2="5"/></>}
      {type === 'trend-up'   && <><polyline points="1,12 5,7 9,10 15,3"/><polyline points="11,3 15,3 15,7"/></>}
      {type === 'trend-down' && <><polyline points="1,4 5,9 9,6 15,13"/><polyline points="11,13 15,13 15,9"/></>}
      {type === 'info'       && <><circle cx="8" cy="8" r="6"/><line x1="8" y1="7" x2="8" y2="11"/><circle cx="8" cy="5" r="0.5" fill={color} stroke="none"/></>}
    </svg>
  );
}

// ── Plan: full-width section ───────────────────────────────────────────────────

export function AdviserPlanSection({
  adviserId, adviserName, riskLevel, year, month, isPulsing, isOpen, onOpen,
}: {
  adviserId:   number;
  adviserName: string;
  riskLevel:   RiskLevel;
  year:        number;
  month:       number;
  isPulsing:   boolean;
  isOpen:      boolean;
  onOpen:      () => void;
}) {
  const detail      = useAdviserInsights(adviserId, year, month);
  const accentColor = RISK_CONFIG[riskLevel].color;

  const isLoading = detail.loadingClosing || detail.loadingRisk || detail.loadingPatterns;
  const closing   = detail.closing;
  const canPlan   = closing && closing.fullMonthGoal > 0 && closing.daysRemaining > 0;

  const plan       = canPlan ? buildAdviserPlan(closing!, detail.risk, detail.patterns) : null;
  const currentDay = closing ? closing.daysInMonth - closing.daysRemaining : 0;

  return (
    <motion.div
      initial={{ opacity: 0, y: 20 }}
      animate={{
        opacity:   1,
        y:         0,
        boxShadow: isPulsing
          ? [`0 0 0 0px ${accentColor}00`, `0 0 0 8px ${accentColor}55`, `0 0 0 0px ${accentColor}00`]
          : `0 0 0 0px ${accentColor}00`,
      }}
      exit={{ opacity: 0, y: 12 }}
      transition={{
        opacity:   { duration: 0.35, ease: 'easeOut' },
        y:         { duration: 0.35, ease: 'easeOut' },
        boxShadow: isPulsing ? { duration: 1.2, times: [0, 0.4, 1], ease: 'easeInOut' } : { duration: 0 },
      }}
      className="rounded-2xl mt-4"
      style={{
        background: 'var(--s-card)',
        border:     `1px solid ${isPulsing ? `${accentColor}60` : 'var(--b-subtle)'}`,
        borderTop:  `2px solid ${accentColor}${isPulsing ? 'ee' : '40'}`,
        transition: 'border-color 0.3s, border-top-color 0.3s',
        overflow:   'hidden',
      }}
    >
      {/* Header — always visible, clickable para toggle */}
      <button
        type="button"
        onClick={onOpen}
        className="w-full text-left px-4 py-3 flex flex-wrap items-center gap-2 sm:flex-nowrap sm:gap-3 cursor-pointer"
        style={{ borderBottom: isOpen ? '1px solid var(--b-subtle)' : 'none', background: `${accentColor}05` }}
      >
        <div className="flex-1 min-w-0">
          <div className="text-[9px] font-black uppercase tracking-[0.3em]" style={{ color: `${accentColor}70` }}>
            Plan de acción
          </div>
          <div className="font-black text-sm truncate" style={{ color: 'var(--t-primary)' }}>{adviserName}</div>
        </div>

        {/* Diagnosis badge (cuando hay datos) */}
        {plan && !isLoading && (
          <div
            className="text-[9px] font-bold px-2.5 py-1 rounded-full shrink-0 max-w-[220px] text-center truncate"
            style={{ color: plan.diagnosisColor, background: `${plan.diagnosisColor}10`, border: `1px solid ${plan.diagnosisColor}25` }}
          >
            {plan.diagnosis}
          </div>
        )}

        {/* Chevron animado */}
        <motion.svg
          width="14" height="14" viewBox="0 0 14 14" fill="none"
          stroke={`${accentColor}80`} strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"
          animate={{ rotate: isOpen ? 180 : 0 }}
          transition={{ duration: 0.3, ease: 'easeInOut' }}
          className="shrink-0"
        >
          <polyline points="2,5 7,10 12,5" />
        </motion.svg>
      </button>

      {/* Body — animado con altura */}
      <AnimatePresence initial={false}>
        {isOpen && (
          <motion.div
            key="plan-body"
            initial={{ height: 0, opacity: 0 }}
            animate={{ height: 'auto', opacity: 1 }}
            exit={{ height: 0, opacity: 0 }}
            transition={{ height: { duration: 0.4, ease: [0.4, 0, 0.2, 1] }, opacity: { duration: 0.25 } }}
            style={{ overflow: 'hidden' }}
          >

      {/* Body content */}
      {isLoading && (
        <div className="grid grid-cols-1 md:grid-cols-3">
          {[...Array(3)].map((_, i) => (
            <div key={i} className="p-4 space-y-3 animate-pulse" style={{ borderBottom: i < 2 ? '1px solid var(--b-subtle)' : 'none' }}>
              {[70, 50, 80, 40].map((w, j) => (
                <div key={j} className="h-3 rounded-lg" style={{ width: `${w}%`, background: 'var(--s-subtle)' }} />
              ))}
            </div>
          ))}
        </div>
      )}

      {!isLoading && !canPlan && (
        <div className="flex flex-col items-center gap-3 py-12">
          <RadarIdle />
          <span className="text-sm font-bold" style={{ color: 'var(--t-muted)' }}>
            {!closing || closing.fullMonthGoal === 0
              ? 'Meta no configurada para este mes'
              : 'El mes ya cerró — el plan aplica para meses activos'}
          </span>
        </div>
      )}

      {!isLoading && canPlan && plan && closing && (
        <div className="grid grid-cols-1 md:grid-cols-3">

          {/* ── Col 1: KPIs + acciones ── */}
          <div className="p-4 space-y-4" style={{ borderBottom: '1px solid var(--b-subtle)' }}>

            {/* KPI tiles */}
            <div className="grid grid-cols-2 gap-2">
              {[
                { label: 'Brecha al 80%',  value: plan.gap80 > 0 ? formatCurrency(plan.gap80) : 'Cubierta',                        color: plan.gap80 > 0 ? AMBER : EMERALD },
                { label: 'Meta por día',   value: closing.daysRemaining > 0 ? formatCurrency(plan.dailyNeeded) : 'N/A',             color: plan.actions[0]?.color ?? AMBER },
                { label: 'Días restantes', value: String(closing.daysRemaining),                                                     color: closing.daysRemaining <= 7 ? RED : 'var(--t-primary)' },
                { label: 'Ritmo histórico',value: formatCurrency(closing.historicalDailyRate) + '/día',                              color: CYAN },
              ].map(({ label, value, color }) => (
                <div key={label} className="rounded-xl px-3 py-2.5" style={{ background: 'var(--s-subtle)' }}>
                  <div className="text-[8px] font-black uppercase tracking-wide mb-0.5" style={{ color: 'var(--t-micro)' }}>{label}</div>
                  <div className="text-xs font-black tabular-nums truncate" style={{ color }}>{value}</div>
                </div>
              ))}
            </div>

            {/* Action list */}
            <div>
              <div className="text-[8px] font-black uppercase tracking-[0.25em] mb-1" style={{ color: 'var(--t-micro)' }}>
                Acciones
              </div>
              <div>
                {plan.actions.map((action, i) => {
                  const isVar    = action.color === 'var(--t-muted)';
                  const hexColor = isVar ? '#888888' : action.color;
                  return (
                    <motion.div
                      key={i}
                      initial={{ opacity: 0, x: -4 }}
                      animate={{ opacity: 1, x: 0 }}
                      transition={{ duration: 0.25, delay: 0.1 + i * 0.06 }}
                      className="flex items-start gap-2.5 py-2.5"
                      style={{ borderBottom: i < plan.actions.length - 1 ? '1px solid var(--b-subtle)' : 'none' }}
                    >
                      <div className="mt-0.5 shrink-0">
                        <PlanIcon type={action.iconType} color={hexColor} />
                      </div>
                      <div className="min-w-0">
                        <div className="text-[10px] font-black leading-tight mb-0.5" style={{ color: isVar ? 'var(--t-muted)' : action.color }}>
                          {action.title}
                        </div>
                        <div className="text-[9px] leading-snug" style={{ color: 'var(--t-secondary)' }}>
                          {action.detail}
                        </div>
                      </div>
                    </motion.div>
                  );
                })}
              </div>
            </div>
          </div>

          {/* ── Col 2: trayectoria ── */}
          <div className="p-4 flex flex-col" style={{ borderBottom: '1px solid var(--b-subtle)' }}>
            <div className="text-[8px] font-black uppercase tracking-[0.25em] mb-0.5 flex items-center" style={{ color: 'var(--t-micro)' }}>
              Trayectoria de recuperación
              <Tooltip text="Cómo evolucionaría tu % de cumplimiento hasta fin de mes según tres escenarios de venta diaria." />
            </div>
            <div className="text-[10px] mb-3" style={{ color: 'var(--t-muted)' }}>
              Proyección desde hoy al cierre del mes
            </div>
            <div className="flex-1 rounded-xl px-3 py-3" style={{ background: 'var(--s-subtle)', border: '1px solid var(--b-subtle)' }}>
              <RecoveryTrajectory closing={closing} />
            </div>
          </div>

          {/* ── Col 3: calendario ── */}
          <div className="p-4 flex flex-col" style={{ borderBottom: '1px solid transparent' }}>
            <div className="text-[8px] font-black uppercase tracking-[0.25em] mb-0.5 flex items-center" style={{ color: 'var(--t-micro)' }}>
              Calendario de sprint
              <Tooltip text="Días restantes coloreados por fuerza histórica. Verde oscuro = días fuertes para concentrar tus mejores gestiones." />
            </div>
            <div className="text-[10px] mb-3" style={{ color: 'var(--t-muted)' }}>
              {closing.daysRemaining} días disponibles este mes
            </div>
            <div className="flex-1 rounded-xl px-3 py-3" style={{ background: 'var(--s-subtle)', border: '1px solid var(--b-subtle)' }}>
              <SprintCalendar
                daysInMonth={closing.daysInMonth}
                currentDay={currentDay}
                patterns={detail.patterns}
              />
            </div>
          </div>

        </div>
      )}

          </motion.div>
        )}
      </AnimatePresence>
    </motion.div>
  );
}
