import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';

vi.mock('@/core/instances/instances', () => ({
  scheduleRepository: {},
  notificationService: { showError: vi.fn(), showSuccess: vi.fn() },
}));

import { SchedulePage } from '@/presentation/pages/SchedulePage';
import { useScheduleStore } from '@/presentation/stores/schedule/schedule.store';
import { useShiftTemplateStore } from '@/presentation/stores/schedule/shiftTemplate.store';
import { useAuthStore } from '@/presentation/stores/auth/auth.store';

const as = (role: string, permissions: string[]) =>
  useAuthStore.setState({ user: { id: '1', username: 'u', email: 'e', token: 't', role, permissions } });

describe('SchedulePage: acciones de escritura por permiso', () => {
  const updateSlot = vi.fn();

  beforeEach(() => {
    updateSlot.mockReset();
    const summary = { id: 1, weekStart: '2026-10-19', weekEnd: '2026-10-25', status: 'DRAFT' as const };
    useScheduleStore.setState({
      summaries: [summary],
      current: { ...summary, slots: [], adviserSummaries: [], warnings: [] },
      fetchAll: async () => {},
      fetchById: async () => {},
      updateSlot,
    });
    useShiftTemplateStore.setState({ templates: [], fetchAll: async () => {} });
  });

  const renderPage = () => render(<MemoryRouter><SchedulePage /></MemoryRouter>);

  it('NATIONAL_MANAGER no ve Auto-generar, Limpiar, Publicar, Reglas, Nueva semana ni la barra de turnos', () => {
    as('NATIONAL_MANAGER', ['DATA_READ', 'VIEW_ALL_STORES', 'STORES_VIEW']);
    renderPage();
    for (const name of [/auto-generar/i, /limpiar/i, /publicar/i, /reglas/i, /nueva semana/i]) {
      expect(screen.queryByRole('button', { name })).toBeNull();
    }
    expect(screen.getByRole('button', { name: /exportar/i })).toBeInTheDocument();
    expect(document.querySelector('[data-tour="shift-bar"]')).toBeNull();
  });

  it('ZONE_COORDINATOR solo ve el horario: tiene DATA_WRITE pero no SCHEDULE_WRITE', () => {
    as('ZONE_COORDINATOR', ['DATA_READ', 'DATA_WRITE', 'REPORTS_EXPORT', 'STORES_VIEW']);
    renderPage();
    for (const name of [/auto-generar/i, /limpiar/i, /publicar/i, /reglas/i, /nueva semana/i]) {
      expect(screen.queryByRole('button', { name })).toBeNull();
    }
    expect(screen.getByRole('button', { name: /exportar/i })).toBeInTheDocument();
    expect(document.querySelector('[data-tour="shift-bar"]')).toBeNull();
  });

  it('STORE_ADMIN las ve', () => {
    as('STORE_ADMIN', ['DATA_READ', 'DATA_WRITE', 'SCHEDULE_WRITE']);
    renderPage();
    expect(screen.getByRole('button', { name: /auto-generar/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /publicar/i })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /nueva semana/i })).toBeInTheDocument();
  });
});
