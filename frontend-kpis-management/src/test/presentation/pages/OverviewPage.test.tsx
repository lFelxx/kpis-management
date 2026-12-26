import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { Overview, Totals } from '@/core/domain/Overview/Overview';

const execute = vi.fn();
vi.mock('@/core/instances/instances', () => ({
  storeRepository: {},
  getOverviewUseCase: { execute: (...a: unknown[]) => execute(...a) },
  exportOverviewUseCase: { execute: vi.fn() },
  notificationService: { showError: vi.fn(), showSuccess: vi.fn() },
}));

import { OverviewPage } from '@/presentation/pages/OverviewPage';
import { RequireOverview } from '@/presentation/routes/RequireOverview';
import { useAuthStore } from '@/presentation/stores/auth/auth.store';
import { useStoreSelectionStore } from '@/presentation/stores/store/useStoreSelectionStore';

const totals = (over: Partial<Totals> = {}): Totals => ({
  sales: 1000, goalToDate: 800, achievementPct: 125, storesWithoutProjection: 0, ...over,
});

const overview = (store2Totals: Totals): Overview => ({
  year: 2026, month: 11, cutoffDate: '2026-11-20',
  company: totals(),
  zones: [{ zoneId: 1, zoneName: 'Central', totals: totals() }],
  storeRanking: [
    { storeId: 1, storeName: 'La Estación', zoneId: 1, zoneName: 'Central', totals: totals(), commissionThresholdPct: 80 },
    { storeId: 2, storeName: 'Tienda Norte', zoneId: 1, zoneName: 'Central', totals: store2Totals, commissionThresholdPct: 80 },
  ],
  atRiskStores: [],
});

const as = (permissions: string[]) =>
  useAuthStore.setState({ user: { id: '1', username: 'u', email: 'e', token: 't', role: 'R', permissions } });

const renderPage = () => render(
  <MemoryRouter initialEntries={['/overview']}>
    <Routes>
      <Route element={<RequireOverview />}>
        <Route path="/overview" element={<OverviewPage />} />
      </Route>
      <Route path="/dashboard" element={<div>pantalla dashboard</div>} />
      <Route path="/schedule" element={<div>pantalla horario</div>} />
    </Routes>
  </MemoryRouter>,
);

describe('OverviewPage', () => {
  beforeEach(() => {
    localStorage.clear();
    execute.mockReset();
    useStoreSelectionStore.setState({
      stores: [{ id: 1, code: '036', name: 'La Estación' }, { id: 2, code: '037', name: 'Tienda Norte' }],
      storeId: 1,
    });
  });

  const openDetail = async () => {
    as(['DATA_READ', 'VIEW_ALL_STORES']);
    execute.mockResolvedValue(overview(totals()));
    renderPage();
    const list = await screen.findByRole('list', { name: 'Tiendas' });
    await userEvent.click(within(list).getByRole('button', { name: /Tienda Norte/ }));
    return screen.findByRole('region', { name: 'Detalle de Tienda Norte' });
  };

  it('desde el detalle abre el dashboard de esa tienda sin recargar la app', async () => {
    const detail = await openDetail();
    await userEvent.click(within(detail).getByRole('button', { name: /Abrir dashboard/ }));
    expect(await screen.findByText('pantalla dashboard')).toBeInTheDocument();
    expect(useStoreSelectionStore.getState().storeId).toBe(2);
    expect(localStorage.getItem('kpis.storeId')).toBe('2');
  });

  it('desde el detalle abre el horario de esa tienda', async () => {
    const detail = await openDetail();
    await userEvent.click(within(detail).getByRole('button', { name: /Ver horario/ }));
    expect(await screen.findByText('pantalla horario')).toBeInTheDocument();
    expect(useStoreSelectionStore.getState().storeId).toBe(2);
  });

  it('proyección nula se muestra como "sin proyección", no como 0', async () => {
    as(['DATA_READ', 'VIEW_ALL_STORES']);
    execute.mockResolvedValue(overview(totals({ storesWithoutProjection: 1 })));
    renderPage();
    await waitFor(() => expect(screen.getAllByText(/sin proyección/i).length).toBeGreaterThan(0));
  });

  it('Descargar Excel solo con REPORTS_EXPORT', async () => {
    execute.mockResolvedValue(overview(totals()));
    as(['DATA_READ', 'VIEW_ALL_STORES']);
    const { unmount } = renderPage();
    await screen.findAllByRole('button', { name: /Tienda Norte/ });
    expect(screen.queryByRole('button', { name: /descargar excel/i })).toBeNull();
    unmount();
    as(['DATA_READ', 'VIEW_ALL_STORES', 'REPORTS_EXPORT']);
    renderPage();
    expect(await screen.findByRole('button', { name: /descargar excel/i })).toBeInTheDocument();
  });

  it('top 3 ordena por venta, no por cumplimiento', async () => {
    as(['DATA_READ', 'VIEW_ALL_STORES']);
    execute.mockResolvedValue(overview(totals({ sales: 5000, achievementPct: 90 })));
    renderPage();
    const top = (await screen.findByRole('heading', { name: /Las 3 tiendas/ })).closest('section')!;
    const names = within(top).getAllByRole('button').map((b) => b.textContent);
    expect(names[0]).toMatch(/Tienda Norte/);
  });

  it('un rol de una sola tienda sin VIEW_ALL_STORES no ve la página', () => {
    as(['DATA_READ']);
    useStoreSelectionStore.setState({ stores: [{ id: 1, code: '036', name: 'La Estación' }], storeId: 1 });
    renderPage();
    expect(screen.getByText('pantalla dashboard')).toBeInTheDocument();
    expect(execute).not.toHaveBeenCalled();
  });

  it('con más de una tienda visible la ve aunque no tenga VIEW_ALL_STORES', async () => {
    as(['DATA_READ']);
    execute.mockResolvedValue(overview(totals()));
    renderPage();
    expect((await screen.findAllByRole('button', { name: /Tienda Norte/ })).length).toBeGreaterThan(0);
  });
});
