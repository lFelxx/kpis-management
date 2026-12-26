import { describe, expect, it } from 'vitest';
import { computeStreak, DailyPulseDay } from '@/core/domain/Metrics/DailyPulse';

const day = (n: number, sales: number, budget = 100): DailyPulseDay =>
  ({ date: `2026-05-${String(n).padStart(2, '0')}`, sales, budget });

describe('computeStreak', () => {
  it('cuenta los días seguidos cumplidos hasta la fecha de corte', () => {
    const s = computeStreak([day(1, 120), day(2, 50), day(3, 100), day(4, 130), day(5, 0)], '2026-05-04', '2026-05-20');
    expect(s.current).toBe(2);
    expect(s.metDays).toBe(3);
    expect(s.closedDays).toBe(4);
    expect(s.states).toEqual(['met', 'missed', 'met', 'met', 'upcoming']);
  });

  it('un día sin presupuesto no corta la racha ni suma', () => {
    const s = computeStreak([day(1, 120), day(2, 0, 0), day(3, 150)], '2026-05-03', '2026-05-20');
    expect(s.current).toBe(2);
    expect(s.states[1]).toBe('off');
  });

  it('el día en curso sin cumplir no rompe la racha', () => {
    const s = computeStreak([day(1, 120), day(2, 40)], '2026-05-02', '2026-05-02');
    expect(s.current).toBe(1);
    expect(s.states[1]).toBe('today');
  });

  it('sin días cerrados la racha es 0', () => {
    expect(computeStreak([day(1, 0)], '2026-04-30', '2026-04-30').current).toBe(0);
  });
});
