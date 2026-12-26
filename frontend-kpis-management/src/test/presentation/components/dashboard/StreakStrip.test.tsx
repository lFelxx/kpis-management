import { render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';

const execute = vi.fn();
vi.mock('@/core/instances/instances', () => ({ getDailyPulseUseCase: { execute: (...a: unknown[]) => execute(...a) } }));

import { StreakStrip } from '@/presentation/components/dashboard/StreakStrip';

describe('StreakStrip', () => {
  beforeEach(() => execute.mockReset());

  it('muestra la racha y un punto por día del mes', async () => {
    execute.mockResolvedValue([
      { date: '2026-05-01', sales: 50, budget: 100 },
      { date: '2026-05-02', sales: 120, budget: 100 },
      { date: '2026-05-03', sales: 200, budget: 100 },
    ]);
    render(<StreakStrip cutoffDate="2026-05-03" />);
    expect(await screen.findByText('2 días seguidos')).toBeInTheDocument();
    expect(screen.getAllByRole('listitem')).toHaveLength(3);
    expect(execute).toHaveBeenCalledWith(2026, 5);
  });

  it('sin presupuesto del mes se ve vacía con todos los días y una indicación', async () => {
    execute.mockResolvedValue([]);
    render(<StreakStrip cutoffDate="2026-05-03" />);
    expect(await screen.findByText('sube el presupuesto del mes para empezar a contar')).toBeInTheDocument();
    expect(screen.getAllByRole('listitem')).toHaveLength(31);
  });
});
