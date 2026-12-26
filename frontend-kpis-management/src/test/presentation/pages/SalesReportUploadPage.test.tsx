import { render, screen } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { SalesReportUploadPage } from '@/presentation/pages/SalesReportUploadPage';
import { useSalesReportStore } from '@/presentation/stores/salesReport/salesReport.store';

describe('SalesReportUploadPage: resultado del CSV', () => {
  beforeEach(() => {
    useSalesReportStore.setState({
      reports: [],
      fetchReports: vi.fn(),
      lastUploadResult: { processedCount: 2, unmatchedVendors: ['Pedro X'], inactiveAdvisers: ['Ana Inactiva'] },
    });
  });

  it('muestra las listas de inactivos y sin coincidencia', () => {
    render(<SalesReportUploadPage />);
    expect(screen.getByText(/Asesores inactivos en el CSV/)).toBeInTheDocument();
    expect(screen.getByText(/Ana Inactiva/)).toBeInTheDocument();
    expect(screen.getByText(/Pedro X/)).toBeInTheDocument();
  });

  it('oculta la lista de inactivos si está vacía', () => {
    useSalesReportStore.setState({ lastUploadResult: { processedCount: 1, unmatchedVendors: [], inactiveAdvisers: [] } });
    render(<SalesReportUploadPage />);
    expect(screen.queryByText(/Asesores inactivos en el CSV/)).toBeNull();
  });
});
