/** Venta de la tienda en un día frente a su presupuesto (budget 0: día sin peso o mes sin plantilla). */
export interface DailyPulseDay {
  date: string;
  sales: number;
  budget: number;
}

export type PulseState = 'met' | 'missed' | 'today' | 'upcoming' | 'off';

export interface Streak {
  current: number;
  metDays: number;
  closedDays: number;
  states: PulseState[];
}

/**
 * Racha de días seguidos cumpliendo el presupuesto, hasta la fecha de corte.
 * Los días sin presupuesto no cuentan ni la rompen; el día en curso solo suma si ya se cumplió.
 */
export function computeStreak(days: DailyPulseDay[], cutoff: string, today: string): Streak {
  const states: PulseState[] = days.map((d) => {
    if (d.budget <= 0) return 'off';
    if (d.date > cutoff) return 'upcoming';
    const met = d.sales >= d.budget;
    if (d.date === today && !met) return 'today';
    return met ? 'met' : 'missed';
  });
  let current = 0;
  for (let i = states.length - 1; i >= 0; i--) {
    if (states[i] === 'met') current++;
    else if (states[i] === 'missed') break;
  }
  return {
    current,
    metDays: states.filter((s) => s === 'met').length,
    closedDays: states.filter((s) => s === 'met' || s === 'missed').length,
    states,
  };
}
