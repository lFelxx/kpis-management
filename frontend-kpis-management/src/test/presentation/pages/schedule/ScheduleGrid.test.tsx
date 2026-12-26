import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';

const showInfo = vi.fn();
vi.mock('@/core/instances/instances', () => ({ notificationService: { showInfo: (...a: unknown[]) => showInfo(...a) } }));

import { ScheduleGrid } from '@/presentation/pages/schedule/ScheduleGrid';
import type { WeeklySchedule } from '@/core/domain/Schedule/Schedule';

const schedule = (status: WeeklySchedule['status']): WeeklySchedule => ({
  id: 1, weekStart: '2026-12-14', weekEnd: '2026-12-20', status, warnings: [],
  adviserSummaries: [{ adviserId: 1, adviserName: 'Ana Ruiz', teamRole: 'ADVISER', restDay: null, totalNetMinutes: 420, workedDays: 1 }],
  slots: [{ id: 9, adviserId: 1, adviserName: 'Ana Ruiz', teamRole: 'ADVISER', dayOfWeek: 1, startTime: '09:50:00', endTime: '17:00:00',
    isRestDay: false, netMinutes: 370, notes: null, shiftTemplateId: 5 }],
});
const brushes = [{ id: 5, name: 'Apertura', color: '#10b981', start: '09:50', end: '17:00', isRest: false, hasLunch: true }];
const weekDates = ['2026-12-14', '2026-12-15', '2026-12-16', '2026-12-17', '2026-12-18', '2026-12-19', '2026-12-20'];

describe('ScheduleGrid: solo lectura', () => {
  it('sin permiso, el turno conserva su color y al tocarlo explica que no puede cambiarlo', async () => {
    const onCellClick = vi.fn();
    render(<ScheduleGrid schedule={schedule('DRAFT')} weekDates={weekDates} brushes={brushes as never} showShiftNames
      onCellClick={onCellClick} onCellDoubleClick={vi.fn()} onReorder={vi.fn()} readOnly />);
    const cell = screen.getByText('Apertura').closest('button')!;
    expect(cell.style.background).toContain('16, 185, 129');
    await userEvent.click(cell);
    expect(onCellClick).not.toHaveBeenCalled();
    expect(showInfo).toHaveBeenCalledWith('No tienes permiso para cambiar el horario: solo puedes consultarlo.', 'schedule-locked');
  });
});
