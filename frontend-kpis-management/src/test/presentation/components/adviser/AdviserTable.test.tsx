import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { cutoffYearMonth, useReportingDateStore } from '@/presentation/stores/ui/reportingDate.store';
import { useSalesReportStore } from '@/presentation/stores/salesReport/salesReport.store';
import { AdviserTable } from '@/presentation/components/adviser/AdviserTable';
import { useAuthStore } from '@/presentation/stores/auth/auth.store';
import { Adviser } from '@/core/domain/Adviser/Adviser';

const advisers = [{ id: '1', name: 'Ana', lastName: 'Pérez', active: true, goalValue: 100, currentMonthSales: 50 }] as unknown as Adviser[];

const renderTable = () => render(<MemoryRouter><AdviserTable advisers={advisers} onSum={() => {}} onEdit={() => {}} /></MemoryRouter>);
const as = (role: string, permissions: string[]) =>
  useAuthStore.setState({ user: { id: '1', username: 'u', email: 'e', token: 't', role, permissions } });

describe('AdviserTable: acciones de escritura por permiso', () => {
  beforeEach(() => useAuthStore.setState({ user: null }));

  it('NATIONAL_MANAGER no ve sumar venta ni editar meta', () => {
    as('NATIONAL_MANAGER', ['DATA_READ', 'VIEW_ALL_STORES', 'STORES_VIEW']);
    renderTable();
    expect(screen.queryByText('Sumar')).toBeNull();
    expect(screen.queryByText('Establecer Meta Global')).toBeNull();
  });

  it('STORE_ADMIN las ve', () => {
    as('STORE_ADMIN', ['DATA_READ', 'DATA_WRITE']);
    renderTable();
    expect(screen.getByText('Sumar')).toBeInTheDocument();
    expect(screen.getByText('Establecer Meta Global')).toBeInTheDocument();
  });
});

describe('AdviserTable: Sumar venta según CSV del mes', () => {
  const MSG = 'Este mes ya tiene reporte CSV; las ventas se cargan desde el archivo';
  const { year, month } = cutoffYearMonth(useReportingDateStore.getState().cutoffDate);
  const setReports = (loadedPeriod: { year: number; month: number } | null, n: number) =>
    useSalesReportStore.setState({ reports: Array(n).fill({ adviserId: 1 }) as never, loadedPeriod, fetchReports: vi.fn() });

  beforeEach(() => as('STORE_ADMIN', ['DATA_READ', 'DATA_WRITE']));

  it('mes verificado sin CSV: habilitado y llama onSum', () => {
    setReports({ year, month }, 0);
    const onSum = vi.fn();
    render(<MemoryRouter><AdviserTable advisers={advisers} onSum={onSum} /></MemoryRouter>);
    const btn = screen.getByText('Sumar');
    expect(btn).not.toHaveAttribute('aria-disabled');
    fireEvent.click(btn);
    expect(onSum).toHaveBeenCalled();
  });

  it('mes con CSV: aria-disabled, enfocable, motivo descrito y no llama onSum', () => {
    setReports({ year, month }, 2);
    const onSum = vi.fn();
    render(<MemoryRouter><AdviserTable advisers={advisers} onSum={onSum} /></MemoryRouter>);
    const btn = screen.getByText('Sumar');
    expect(btn).toHaveAttribute('aria-disabled', 'true');
    expect(btn).not.toBeDisabled();
    expect(btn).toHaveAccessibleDescription(MSG);
    fireEvent.click(btn);
    expect(onSum).not.toHaveBeenCalled();
  });

  it('reports de otro mes no se usan: bloqueado como "verificando"', () => {
    setReports({ year: year - 1, month }, 0);
    renderTable();
    expect(screen.getByText('Sumar')).toHaveAttribute('aria-disabled', 'true');
    expect(screen.getByText('Sumar')).toHaveAccessibleDescription(/Verificando/);
  });
});
