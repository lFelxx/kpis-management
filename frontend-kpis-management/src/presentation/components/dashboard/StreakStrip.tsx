import { useEffect, useState } from 'react';
import { motion, useReducedMotion } from 'framer-motion';
import { FaFire } from 'react-icons/fa';
import { getDailyPulseUseCase } from '../../../core/instances/instances';
import { computeStreak, DailyPulseDay, PulseState } from '../../../core/domain/Metrics/DailyPulse';
import { cutoffYearMonth } from '../../stores/ui/reportingDate.store';
import { formatCurrency } from '../../lib/format';
import { formatDate } from '../../lib/dates';

const DOT: Record<PulseState, string> = {
  met: 'h-3.5 w-3.5 bg-emerald-500',
  missed: 'h-3.5 w-3.5 bg-rose-400/40 dark:bg-rose-400/30',
  today: 'h-3.5 w-3.5 border-2 border-emerald-500',
  upcoming: 'h-3.5 w-3.5 border border-[var(--b-strong)]',
  off: 'h-1.5 w-1.5 bg-[var(--b-strong)]',
};

const LABEL: Record<PulseState, string> = {
  met: 'cumplido', missed: 'no cumplido', today: 'en curso', upcoming: 'por venir', off: 'sin presupuesto',
};

const localToday = () => new Date().toLocaleDateString('en-CA');

/** Racha de días seguidos cumpliendo el presupuesto diario de la tienda. Sin presupuesto del mes se ve vacía, sin desaparecer. */
export function StreakStrip({ cutoffDate }: { cutoffDate: string }) {
  const [days, setDays] = useState<DailyPulseDay[]>([]);
  const reduceMotion = useReducedMotion();
  const { year, month } = cutoffYearMonth(cutoffDate);

  useEffect(() => {
    let current = true;
    getDailyPulseUseCase.execute(year, month)
      .then((d) => current && setDays(d))
      .catch(() => current && setDays([])); // si falla se ve como mes sin presupuesto
    return () => { current = false; };
  }, [year, month]);

  const monthDays = days.length > 0 ? days : emptyMonth(year, month);
  const hasBudget = monthDays.some((d) => d.budget > 0);
  const streak = computeStreak(monthDays, cutoffDate, localToday());
  const streakStart = streakStartIndex(streak.states, streak.current);
  const onFire = streak.current > 0;

  return (
    <motion.section
      aria-label="Racha de cumplimiento del presupuesto diario"
      title="Días seguidos en que la tienda vendió al menos su presupuesto del día"
      initial={{ opacity: 0, y: 12 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.4 }}
      className="mb-6 md:mb-8 flex flex-col gap-4 rounded-[1.4rem] p-5 md:flex-row md:items-center md:gap-8"
      style={{ background: 'var(--s-card)', border: '1px solid var(--b-line)', boxShadow: '0 1px 3px oklch(0 0 0 / 0.06)' }}
    >
      <div className="flex shrink-0 items-center gap-3 md:w-80">
        <motion.span
          className={`flex h-11 w-11 items-center justify-center rounded-2xl ${onFire ? 'bg-amber-500/15 text-amber-500' : 'bg-[var(--s-subtle)] text-[var(--t-micro)]'}`}
          animate={onFire && !reduceMotion ? { scale: [1, 1.08, 1], rotate: [-3, 3, -3] } : undefined}
          transition={{ duration: 2.4, repeat: Infinity, ease: 'easeInOut' }}
        >
          <FaFire size={18} aria-hidden="true" />
        </motion.span>
        <div className="min-w-0">
          <p className="text-[11px] font-bold" style={{ color: 'var(--t-muted)' }}>Racha de cumplimiento del presupuesto diario</p>
          <p className="text-lg font-black leading-tight tracking-tight" style={{ color: 'var(--t-primary)' }}>
            {onFire ? `${streak.current} ${streak.current === 1 ? 'día' : 'días'} seguidos` : 'Sin racha activa'}
          </p>
          <p className="text-xs font-medium" style={{ color: 'var(--t-muted)' }}>
            {!hasBudget ? 'sube el presupuesto del mes para empezar a contar'
              : onFire ? 'cumpliendo el presupuesto diario' : 'cumple el presupuesto de un día para empezarla'}
            {streak.closedDays > 0 && ` · ${streak.metDays} de ${streak.closedDays} en el mes`}
          </p>
        </div>
      </div>

      <ol role="list" aria-label="Días del mes" className="flex flex-1 flex-wrap items-center gap-1.5">
        {monthDays.map((d, i) => {
          const state = hasBudget ? streak.states[i] : 'upcoming';
          const inStreak = state === 'met' && i >= streakStart;
          return (
            <motion.li
              key={d.date}
              title={`${formatDate(d.date)} · ${LABEL[state]}${d.budget > 0 ? ` · ${formatCurrency(d.sales)} de ${formatCurrency(d.budget)}` : ''}`}
              aria-label={`${formatDate(d.date)}: ${LABEL[state]}`}
              initial={reduceMotion ? false : { opacity: 0, scale: 0.4 }}
              animate={{ opacity: 1, scale: 1 }}
              transition={{ delay: 0.15 + i * 0.015 }}
              className="flex h-4 w-4 items-center justify-center"
            >
              <span className={`block rounded-full ${DOT[state]} ${inStreak ? 'shadow-[0_0_8px] shadow-emerald-500/60' : ''} ${state === 'today' && !reduceMotion ? 'animate-pulse' : ''}`} />
            </motion.li>
          );
        })}
      </ol>
    </motion.section>
  );
}

function emptyMonth(year: number, month: number): DailyPulseDay[] {
  const total = new Date(year, month, 0).getDate();
  return Array.from({ length: total }, (_, i) =>
    ({ date: `${year}-${String(month).padStart(2, '0')}-${String(i + 1).padStart(2, '0')}`, sales: 0, budget: 0 }));
}

/** Índice del primer día de la racha actual (los días sin presupuesto en medio no la cortan). */
function streakStartIndex(states: PulseState[], current: number): number {
  let remaining = current;
  for (let i = states.length - 1; i >= 0 && remaining > 0; i--) {
    if (states[i] === 'met' && --remaining === 0) return i;
  }
  return states.length;
}
